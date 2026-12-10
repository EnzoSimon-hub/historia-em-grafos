package br.historiaemgrafos.api.historico;

import br.historiaemgrafos.api.erro.DadosInvalidosException;
import br.historiaemgrafos.api.erro.ErroDeCampo;
import br.historiaemgrafos.api.evento.EventoEntrada;
import br.historiaemgrafos.api.evento.EventoService;
import br.historiaemgrafos.api.local.LocalEntrada;
import br.historiaemgrafos.api.local.LocalService;
import br.historiaemgrafos.api.participacao.ParticipacaoEntrada;
import br.historiaemgrafos.api.participacao.ParticipacaoService;
import br.historiaemgrafos.api.personagem.PersonagemEntrada;
import br.historiaemgrafos.api.personagem.PersonagemService;
import br.historiaemgrafos.api.relacao.RelacaoEntrada;
import br.historiaemgrafos.api.relacao.RelacaoService;
import br.historiaemgrafos.api.usuario.Papel;
import br.historiaemgrafos.api.usuario.Usuario;
import br.historiaemgrafos.api.usuario.UsuarioRepository;
import br.historiaemgrafos.api.validacao.ValidadorDeCampos;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.RecordComponent;
import java.time.Clock;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O ponto único por onde toda escrita no acervo passa — direta (confiável, curador) ou
 * vinda de uma contribuição aprovada.
 *
 * Para cada escrita: exige fonte de quem não é curador, lê o estado do alvo antes, chama o
 * serviço de sempre (com todas as validações de hoje), lê o estado depois e grava um
 * {@link Registro}. Se o serviço recusar (400, 404...), nada é registrado.
 */
@Service
public class EscritaNoAcervo {

    /** O que a escrita devolveu, o alvo (id ou "origem|tipo|destino") e se criou algo novo. */
    public record Resultado(Object resposta, String alvo, boolean criado) {
    }

    private final PersonagemService personagens;
    private final EventoService eventos;
    private final LocalService locais;
    private final RelacaoService relacoes;
    private final ParticipacaoService participacoes;
    private final HistoricoRepository historico;
    private final UsuarioRepository usuarios;
    private final ValidadorDeCampos validador;
    private final JsonMapper json;
    private final Clock relogio;

    public EscritaNoAcervo(PersonagemService personagens, EventoService eventos, LocalService locais,
                           RelacaoService relacoes, ParticipacaoService participacoes, HistoricoRepository historico,
                           UsuarioRepository usuarios, ValidadorDeCampos validador, JsonMapper json, Clock relogio) {
        this.personagens = personagens;
        this.eventos = eventos;
        this.locais = locais;
        this.relacoes = relacoes;
        this.participacoes = participacoes;
        this.historico = historico;
        this.usuarios = usuarios;
        this.validador = validador;
        this.json = json;
        this.relogio = relogio;
    }

    /**
     * @param alvo         id da entidade (editar/excluir) ou "personagem|evento" (participação);
     *                     ignorado em criação e em relação (o trio vem nos dados)
     * @param dados        a *Entrada da operação (ou um JSON equivalente)
     * @param login        quem escreve (fica como autor e no registro)
     * @param contribuicao id da contribuição aprovada, ou null para escrita direta
     */
    public Resultado executar(Operacao op, String alvo, Object dados, String login, String contribuicao) {
        Object entrada = converter(op, dados);
        if (op.pedeFonte()) {
            exigirFonte(entrada, login);
        }
        Object antes = estadoAtual(op, alvo, entrada);
        Resultado resultado = aplicar(op, alvo, entrada, login);
        Object depois = op.name().startsWith("EXCLUIR_") || op.name().startsWith("DESVINCULAR_")
                ? null : resultado.resposta();
        historico.registrar(relogio.instant(), op, resultado.alvo(), paraJson(antes), paraJson(depois),
                login, contribuicao);
        return resultado;
    }

    /**
     * Estado do alvo antes da escrita (null se ainda não existe). Para exclusão de entidade,
     * guarda também as relações dela, que saem junto (DETACH DELETE) e o desfazer recria.
     */
    private Object estadoAtual(Operacao op, String alvo, Object entrada) {
        return switch (op) {
            case CRIAR_PERSONAGEM, CRIAR_EVENTO, CRIAR_LOCAL -> null;
            case EDITAR_PERSONAGEM -> personagens.buscar(alvo);
            case EDITAR_EVENTO -> eventos.buscar(alvo);
            case EDITAR_LOCAL -> locais.buscar(alvo);
            case EXCLUIR_PERSONAGEM -> comRelacoes(personagens.buscar(alvo), alvo);
            case EXCLUIR_EVENTO -> comRelacoes(eventos.buscar(alvo), alvo);
            case EXCLUIR_LOCAL -> comRelacoes(locais.buscar(alvo), alvo);
            case VINCULAR_RELACAO, DESVINCULAR_RELACAO -> {
                RelacaoEntrada r = (RelacaoEntrada) entrada;
                yield relacoes.buscar(r.origem(), r.tipo(), r.destino()).orElse(null);
            }
            case VINCULAR_PARTICIPACAO, DESVINCULAR_PARTICIPACAO -> {
                String[] pontas = pontas(alvo, 2);
                yield participacoes.talvez(pontas[0], pontas[1]).orElse(null);
            }
        };
    }

    private Map<String, Object> comRelacoes(Object entidade, String id) {
        Map<String, Object> antes = new LinkedHashMap<>();
        antes.put("entidade", entidade);
        antes.put("relacoes", relacoes.listar(id));
        return antes;
    }

    private Resultado aplicar(Operacao op, String alvo, Object entrada, String login) {
        switch (op) {
            case CRIAR_PERSONAGEM -> {
                var r = personagens.criar((PersonagemEntrada) entrada, login);
                return new Resultado(r, r.id(), true);
            }
            case EDITAR_PERSONAGEM -> {
                return new Resultado(personagens.atualizar(alvo, (PersonagemEntrada) entrada, login), alvo, false);
            }
            case EXCLUIR_PERSONAGEM -> personagens.remover(alvo);
            case CRIAR_EVENTO -> {
                var r = eventos.criar((EventoEntrada) entrada, login);
                return new Resultado(r, r.id(), true);
            }
            case EDITAR_EVENTO -> {
                return new Resultado(eventos.atualizar(alvo, (EventoEntrada) entrada, login), alvo, false);
            }
            case EXCLUIR_EVENTO -> eventos.remover(alvo);
            case CRIAR_LOCAL -> {
                var r = locais.criar((LocalEntrada) entrada, login);
                return new Resultado(r, r.id(), true);
            }
            case EDITAR_LOCAL -> {
                return new Resultado(locais.atualizar(alvo, (LocalEntrada) entrada, login), alvo, false);
            }
            case EXCLUIR_LOCAL -> locais.remover(alvo);
            case VINCULAR_RELACAO -> {
                RelacaoEntrada r = (RelacaoEntrada) entrada;
                RelacaoService.Gravacao g = relacoes.vincular(r, login);
                return new Resultado(g.relacao(), trio(r), g.criada());
            }
            case DESVINCULAR_RELACAO -> {
                RelacaoEntrada r = (RelacaoEntrada) entrada;
                relacoes.desvincular(r.origem(), r.tipo(), r.destino());
                return new Resultado(null, trio(r), false);
            }
            case VINCULAR_PARTICIPACAO -> {
                String[] pontas = pontas(alvo, 2);
                ParticipacaoService.Vinculado v = participacoes.vincular(pontas[0], pontas[1],
                        (ParticipacaoEntrada) entrada, login);
                return new Resultado(v.participacao(), alvo, v.criada());
            }
            case DESVINCULAR_PARTICIPACAO -> {
                String[] pontas = pontas(alvo, 2);
                participacoes.desvincular(pontas[0], pontas[1]);
            }
        }
        return new Resultado(null, alvo, false);
    }

    /** "origem|tipo|destino": o alvo de uma relação no histórico. */
    public static String trio(RelacaoEntrada r) {
        return r.origem() + "|" + r.tipo() + "|" + r.destino();
    }

    /** Separa "a|b" (ou "a|b|c") nas partes. */
    public static String[] pontas(String alvo, int quantas) {
        String[] partes = alvo == null ? new String[0] : alvo.split("\\|", -1);
        if (partes.length != quantas) {
            throw new DadosInvalidosException(List.of(new ErroDeCampo("alvo", "formato inválido")));
        }
        return partes;
    }

    /** Converte os dados recebidos (objeto já tipado ou JSON) para a *Entrada da operação. */
    public Object converter(Operacao op, Object dados) {
        Class<?> tipo = tipoDaEntrada(op);
        if (tipo == null || dados == null || tipo.isInstance(dados)) {
            return dados;
        }
        return json.convertValue(dados, tipo);
    }

    static Class<?> tipoDaEntrada(Operacao op) {
        return switch (op) {
            case CRIAR_PERSONAGEM, EDITAR_PERSONAGEM -> PersonagemEntrada.class;
            case CRIAR_EVENTO, EDITAR_EVENTO -> EventoEntrada.class;
            case CRIAR_LOCAL, EDITAR_LOCAL -> LocalEntrada.class;
            case VINCULAR_RELACAO, DESVINCULAR_RELACAO -> RelacaoEntrada.class;
            case VINCULAR_PARTICIPACAO -> ParticipacaoEntrada.class;
            default -> null;
        };
    }

    /**
     * Quem não é curador precisa dizer de onde veio a informação. O erro de fonte sai junto
     * com os demais erros de campo, na ordem dos campos da entrada.
     */
    private void exigirFonte(Object entrada, String login) {
        Papel papel = login == null ? null : usuarios.buscar(login).map(Usuario::papel).orElse(null);
        if (papel == Papel.CURADOR || entrada == null) {
            return;
        }
        String fonte = (String) valor(entrada, "fonte");
        if (fonte == null || fonte.isBlank()) {
            List<String> ordem = Arrays.stream(entrada.getClass().getRecordComponents())
                    .map(RecordComponent::getName).toList();
            Map<String, String> extras = new LinkedHashMap<>();
            extras.put("fonte", "é obrigatória");
            validador.validar(entrada, ordem, extras);
        }
    }

    private static Object valor(Object registro, String campo) {
        try {
            for (RecordComponent c : registro.getClass().getRecordComponents()) {
                if (c.getName().equals(campo)) {
                    return c.getAccessor().invoke(registro);
                }
            }
            return null;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    String paraJson(Object valor) {
        return valor == null ? null : json.writeValueAsString(valor);
    }
}
