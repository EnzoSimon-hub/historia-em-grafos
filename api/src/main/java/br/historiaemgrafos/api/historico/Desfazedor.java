package br.historiaemgrafos.api.historico;

import br.historiaemgrafos.api.erro.ConflitoException;
import br.historiaemgrafos.api.erro.DadosInvalidosException;
import br.historiaemgrafos.api.erro.RecursoNaoEncontradoException;
import br.historiaemgrafos.api.evento.EventoEntrada;
import br.historiaemgrafos.api.evento.EventoResposta;
import br.historiaemgrafos.api.evento.EventoService;
import br.historiaemgrafos.api.local.LocalEntrada;
import br.historiaemgrafos.api.local.LocalResposta;
import br.historiaemgrafos.api.local.LocalService;
import br.historiaemgrafos.api.participacao.ParticipacaoEntrada;
import br.historiaemgrafos.api.participacao.ParticipacaoService;
import br.historiaemgrafos.api.personagem.PersonagemEntrada;
import br.historiaemgrafos.api.personagem.PersonagemResposta;
import br.historiaemgrafos.api.personagem.PersonagemService;
import br.historiaemgrafos.api.relacao.RelacaoEntrada;
import br.historiaemgrafos.api.relacao.RelacaoService;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Desfaz o que uma pessoa publicou, do registro mais novo para o mais antigo.
 *
 * Só mexe num alvo se ele ainda está exatamente como a pessoa deixou (estado atual igual
 * ao "depois" do registro). Se alguém alterou depois, não toca e devolve como conflito,
 * para o curador revisar à mão — assim o trabalho bom de terceiros nunca é apagado.
 * O desfazer não gera registros novos.
 */
@Service
public class Desfazedor {

    public record Relatorio(int desfeitos, List<Conflito> conflitos) {
    }

    public record Conflito(String registro, String alvo, String motivo) {
    }

    static final String ALTERADO_DEPOIS = "alterado depois por outra pessoa";
    public static final String RELACOES_DE_OUTROS = "tem relações criadas por outra pessoa";

    private final HistoricoRepository historico;
    private final PersonagemService personagens;
    private final EventoService eventos;
    private final LocalService locais;
    private final RelacaoService relacoes;
    private final ParticipacaoService participacoes;
    private final JsonMapper json;

    public Desfazedor(HistoricoRepository historico, PersonagemService personagens, EventoService eventos,
                      LocalService locais, RelacaoService relacoes, ParticipacaoService participacoes,
                      JsonMapper json) {
        this.historico = historico;
        this.personagens = personagens;
        this.eventos = eventos;
        this.locais = locais;
        this.relacoes = relacoes;
        this.participacoes = participacoes;
        this.json = json;
    }

    public Relatorio desfazer(String login) {
        int desfeitos = 0;
        List<Conflito> conflitos = new ArrayList<>();
        for (Registro r : historico.doUsuario(login)) {
            if (r.desfeito()) {
                continue;
            }
            if (!Objects.equals(comparavel(r.operacao(), atual(r)), comparavel(r.operacao(), arvore(r.depois())))) {
                conflitos.add(new Conflito(r.id(), r.alvo(), ALTERADO_DEPOIS));
                continue;
            }
            if (temRelacoesDeOutros(r, login)) {
                conflitos.add(new Conflito(r.id(), r.alvo(), RELACOES_DE_OUTROS));
                continue;
            }
            try {
                restaurar(r);
                historico.marcarDesfeito(r.id());
                desfeitos++;
            } catch (RecursoNaoEncontradoException | DadosInvalidosException | ConflitoException e) {
                conflitos.add(new Conflito(r.id(), r.alvo(), e.getMessage()));
            }
        }
        return new Relatorio(desfeitos, conflitos);
    }

    /*
     * Desfazer uma criação apaga a entidade com todas as relações dela. Se outra
     * pessoa ligou algo a ela depois, apagar levaria junto o trabalho dessa pessoa:
     * vira conflito. (As relações da própria pessoa já foram desfeitas antes, porque
     * o desfazer vai do registro mais novo para o mais antigo.)
     */
    private boolean temRelacoesDeOutros(Registro r, String login) {
        if (!r.operacao().name().startsWith("CRIAR_")) {
            return false;
        }
        try {
            return relacoes.listar(r.alvo()).stream().anyMatch(rel -> !login.equals(rel.autor()));
        } catch (RecursoNaoEncontradoException e) {
            return false;
        }
    }

    /** Estado atual do alvo, no mesmo formato JSON do registro (null se não existe). */
    private JsonNode atual(Registro r) {
        try {
            Object atual = switch (r.operacao()) {
                case CRIAR_PERSONAGEM, EDITAR_PERSONAGEM, EXCLUIR_PERSONAGEM -> personagens.buscar(r.alvo());
                case CRIAR_EVENTO, EDITAR_EVENTO, EXCLUIR_EVENTO -> eventos.buscar(r.alvo());
                case CRIAR_LOCAL, EDITAR_LOCAL, EXCLUIR_LOCAL -> locais.buscar(r.alvo());
                case VINCULAR_RELACAO, DESVINCULAR_RELACAO -> {
                    String[] t = EscritaNoAcervo.pontas(r.alvo(), 3);
                    yield relacoes.buscar(t[0], t[1], t[2]).orElse(null);
                }
                case VINCULAR_PARTICIPACAO, DESVINCULAR_PARTICIPACAO -> {
                    String[] p = EscritaNoAcervo.pontas(r.alvo(), 2);
                    yield participacoes.talvez(p[0], p[1]).orElse(null);
                }
            };
            return atual == null ? null : json.valueToTree(atual);
        } catch (RecursoNaoEncontradoException | DadosInvalidosException e) {
            return null;
        }
    }

    /**
     * O que conta para dizer "ninguém mexeu": a entidade inteira; numa relação ou
     * participação, só o que é dela (descrição, fonte, autor) — renomear uma das pontas
     * não é mexer na relação.
     */
    private static JsonNode comparavel(Operacao op, JsonNode estado) {
        if (estado == null || estado.isNull()) {
            return null;
        }
        if (op.name().endsWith("_RELACAO") || op.name().endsWith("_PARTICIPACAO")) {
            ObjectNode proprio = ((ObjectNode) estado).objectNode();
            for (String campo : List.of("descricao", "fonte", "autor")) {
                proprio.set(campo, estado.get(campo));
            }
            return proprio;
        }
        return estado;
    }

    private void restaurar(Registro r) {
        JsonNode antes = arvore(r.antes());
        switch (r.operacao()) {
            case CRIAR_PERSONAGEM -> personagens.remover(r.alvo());
            case CRIAR_EVENTO -> eventos.remover(r.alvo());
            case CRIAR_LOCAL -> locais.remover(r.alvo());
            case EDITAR_PERSONAGEM -> personagens.atualizar(r.alvo(),
                    json.treeToValue(antes, PersonagemEntrada.class), texto(antes, "autor"));
            case EDITAR_EVENTO -> eventos.atualizar(r.alvo(),
                    json.treeToValue(antes, EventoEntrada.class), texto(antes, "autor"));
            case EDITAR_LOCAL -> locais.atualizar(r.alvo(),
                    json.treeToValue(antes, LocalEntrada.class), texto(antes, "autor"));
            case EXCLUIR_PERSONAGEM -> {
                personagens.restaurar(json.treeToValue(antes.get("entidade"), PersonagemResposta.class));
                recriarRelacoes(antes.get("relacoes"));
            }
            case EXCLUIR_EVENTO -> {
                eventos.restaurar(json.treeToValue(antes.get("entidade"), EventoResposta.class));
                recriarRelacoes(antes.get("relacoes"));
            }
            case EXCLUIR_LOCAL -> {
                locais.restaurar(json.treeToValue(antes.get("entidade"), LocalResposta.class));
                recriarRelacoes(antes.get("relacoes"));
            }
            case VINCULAR_RELACAO, DESVINCULAR_RELACAO -> {
                String[] t = EscritaNoAcervo.pontas(r.alvo(), 3);
                if (antes == null) {
                    relacoes.desvincular(t[0], t[1], t[2]);
                } else {
                    relacoes.vincular(new RelacaoEntrada(t[0], t[1], t[2], texto(antes, "descricao"),
                            texto(antes, "fonte")), texto(antes, "autor"));
                }
            }
            case VINCULAR_PARTICIPACAO, DESVINCULAR_PARTICIPACAO -> {
                String[] p = EscritaNoAcervo.pontas(r.alvo(), 2);
                if (antes == null) {
                    participacoes.desvincular(p[0], p[1]);
                } else {
                    participacoes.vincular(p[0], p[1], new ParticipacaoEntrada(texto(antes, "descricao"),
                            texto(antes, "fonte")), texto(antes, "autor"));
                }
            }
        }
    }

    /** Recria as relações que saíram junto com a entidade, quando a outra ponta ainda existe. */
    private void recriarRelacoes(JsonNode lista) {
        if (lista == null) {
            return;
        }
        for (JsonNode rel : lista) {
            try {
                relacoes.vincular(new RelacaoEntrada(rel.get("origem").get("id").asString(), texto(rel, "tipo"),
                        rel.get("destino").get("id").asString(), texto(rel, "descricao"), texto(rel, "fonte")),
                        texto(rel, "autor"));
            } catch (RecursoNaoEncontradoException | DadosInvalidosException e) {
                /* A outra ponta também foi excluída: essa relação não tem como voltar. */
            }
        }
    }

    private JsonNode arvore(String texto) {
        return texto == null ? null : json.readTree(texto);
    }

    private static String texto(JsonNode no, String campo) {
        JsonNode valor = no == null ? null : no.get(campo);
        return valor == null || valor.isNull() ? null : valor.asString();
    }
}
