package br.historiaemgrafos.api.auditoria;

import br.historiaemgrafos.api.contribuicao.Contribuicao;
import br.historiaemgrafos.api.contribuicao.ContribuicaoProposta;
import br.historiaemgrafos.api.contribuicao.ContribuicaoService;
import br.historiaemgrafos.api.contribuicao.Parecer;
import br.historiaemgrafos.api.evento.EventoResposta;
import br.historiaemgrafos.api.evento.EventoService;
import br.historiaemgrafos.api.local.LocalService;
import br.historiaemgrafos.api.personagem.PersonagemResposta;
import br.historiaemgrafos.api.personagem.PersonagemService;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.CredentialResolutionException;
import com.anthropic.errors.NoCredentialsException;
import com.anthropic.errors.OverloadedException;
import com.anthropic.errors.PermissionDeniedException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.ServiceUnavailableException;
import com.anthropic.errors.UnauthorizedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.UncheckedIOException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A IA auditora. "O código busca, a IA julga": o código encontra as entidades no Wikidata
 * e busca as afirmações (E1, E2…); o Claude só lê e classifica; o código confere que cada
 * evidência citada existe. Qualquer falha vira INDISPONIVEL — a fila funciona do mesmo jeito.
 */
@Service
public class Auditor {

    private static final Logger LOG = LoggerFactory.getLogger(Auditor.class);
    static final String SEM_ENTIDADE = "O Wikidata não tem um item que corresponda com segurança a %s.";
    static final String SEM_AFIRMACOES = "O Wikidata não tem afirmações que decidam esta contribuição.";

    /* Explicações do INDISPONIVEL: para o curador, sem o erro cru (que vai só para o log). */
    static final String SEM_CREDENCIAL =
            "A IA auditora não tem credencial nesta máquina (ant auth login ou ANTHROPIC_API_KEY). A fila funciona sem ela.";
    static final String SEM_CONEXAO = "Sem conexão com o Wikidata ou com a IA agora. Tente “Auditar de novo” mais tarde.";
    static final String IA_OCUPADA = "A IA está ocupada agora. Tente “Auditar de novo” em alguns minutos.";
    static final String RECUSOU = "A IA não quis avaliar esta contribuição. Revise à mão.";
    static final String DESLIGADA =
            "A auditoria automática está desligada neste servidor. Use “Auditar de novo” para pedir o parecer.";
    static final String FALHA_GERAL = "Não foi possível auditar agora. Tente “Auditar de novo” mais tarde.";

    /** Uma entidade do acervo a ser encontrada no Wikidata. */
    record Alvo(String nome, String especie, Integer ano) {
    }

    private final ContribuicaoService contribuicoes;
    private final FonteWikidata wikidata;
    private final Juiz juiz;
    private final PersonagemService personagens;
    private final EventoService eventos;
    private final LocalService locais;
    private final JsonMapper json;
    private final Clock relogio;
    private final boolean automatica;

    public Auditor(ContribuicaoService contribuicoes, FonteWikidata wikidata, Juiz juiz, PersonagemService personagens,
                   EventoService eventos, LocalService locais, JsonMapper json, Clock relogio,
                   @Value("${auditoria.ativa:true}") boolean automatica) {
        this.contribuicoes = contribuicoes;
        this.wikidata = wikidata;
        this.juiz = juiz;
        this.personagens = personagens;
        this.eventos = eventos;
        this.locais = locais;
        this.json = json;
        this.relogio = relogio;
        this.automatica = automatica;
    }

    /** Toda contribuição nova é auditada em segundo plano (desligado com auditoria.ativa=false). */
    @Async
    @EventListener
    public void aoPropor(ContribuicaoProposta proposta) {
        if (automatica) {
            auditar(proposta.id());
        }
    }

    /**
     * Com a auditoria automática desligada, a contribuição já nasce com parecer
     * "indisponível" (na mesma requisição, sem disputar com uma auditoria pedida
     * depois): sem isso a fila mostraria "Auditando…" para sempre.
     */
    @EventListener
    public void marcarSeDesligada(ContribuicaoProposta proposta) {
        if (!automatica) {
            contribuicoes.salvarParecer(proposta.id(), Parecer.indisponivel(DESLIGADA, relogio.instant()));
        }
    }

    /** Audita em segundo plano (o "Auditar de novo" do curador não espera Wikidata e IA). */
    @Async
    public void auditarDepois(String id) {
        auditar(id);
    }

    /** Audita agora e salva o parecer na contribuição. */
    public Parecer auditar(String id) {
        Parecer parecer;
        try {
            parecer = julgar(contribuicoes.encontrar(id));
        } catch (RuntimeException e) {
            LOG.warn("Auditoria de {} indisponível: {}", id, e.toString());
            parecer = Parecer.indisponivel(explicar(e), relogio.instant());
        }
        contribuicoes.salvarParecer(id, parecer);
        return parecer;
    }

    private Parecer julgar(Contribuicao c) {
        JsonNode dados = json.readTree(c.dados());
        List<Alvo> alvos = alvos(c, dados);
        Map<String, String> entidades = new LinkedHashMap<>();
        List<String> qids = new ArrayList<>();
        for (Alvo alvo : alvos) {
            Candidato escolhido = escolher(wikidata.buscar(alvo.nome(), alvo.especie()), alvo.ano());
            if (escolhido == null) {
                return new Parecer("SEM_DADOS", SEM_ENTIDADE.formatted(alvo.nome()), List.of(), entidades,
                        relogio.instant());
            }
            entidades.put(alvo.nome(), escolhido.qid());
            qids.add(escolhido.qid());
        }
        List<String> propriedades = switch (c.operacao()) {
            case VINCULAR_RELACAO -> PropriedadesWikidata.para(dados.path("tipo").asString(),
                    alvos.get(0).especie(), alvos.get(1).especie());
            default -> PropriedadesWikidata.DATAS;
        };
        List<Afirmacao> afirmacoes = wikidata.afirmacoes(qids.get(0), qids.size() > 1 ? qids.get(1) : null,
                propriedades);
        if (afirmacoes.isEmpty()) {
            return new Parecer("SEM_DADOS", SEM_AFIRMACOES, List.of(), entidades, relogio.instant());
        }
        Julgamento j = juiz.julgar(emTexto(c, dados, alvos), afirmacoes);
        return ConferirEvidencias.aplicar(j, afirmacoes, entidades, relogio.instant());
    }

    /** As entidades envolvidas: a criada/editada, ou as duas pontas da relação (lidas do acervo). */
    private List<Alvo> alvos(Contribuicao c, JsonNode dados) {
        return switch (c.operacao()) {
            case CRIAR_PERSONAGEM, EDITAR_PERSONAGEM -> List.of(new Alvo(dados.path("nome").asString(), "Personagem",
                    inteiro(dados.path("nascimento"))));
            case CRIAR_EVENTO, EDITAR_EVENTO -> List.of(new Alvo(dados.path("nome").asString(), "Evento",
                    ano(dados.path("data").asString(null))));
            case CRIAR_LOCAL, EDITAR_LOCAL -> List.of(new Alvo(dados.path("nome").asString(), "Local", null));
            case VINCULAR_RELACAO -> List.of(doAcervo(dados.path("origem").asString()),
                    doAcervo(dados.path("destino").asString()));
            default -> throw new IllegalStateException("operação sem auditoria: " + c.operacao());
        };
    }

    private Alvo doAcervo(String id) {
        if (id.startsWith("PER-")) {
            PersonagemResposta p = personagens.buscar(id);
            return new Alvo(p.nome(), "Personagem", p.nascimento());
        }
        if (id.startsWith("EVE-")) {
            EventoResposta e = eventos.buscar(id);
            return new Alvo(e.nome(), "Evento", ano(e.data()));
        }
        return new Alvo(locais.buscar(id).nome(), "Local", null);
    }

    /**
     * O candidato certo: com ano no acervo, o primeiro cujo ano bate (±2); sem ano, o mais
     * relevante da busca. Nenhum → null (melhor SEM_DADOS do que auditar a pessoa errada).
     */
    static Candidato escolher(List<Candidato> candidatos, Integer ano) {
        if (candidatos.isEmpty()) {
            return null;
        }
        if (ano == null) {
            return candidatos.get(0);
        }
        return candidatos.stream()
                .filter(c -> c.nascimento() != null && Math.abs(c.nascimento() - ano) <= 2)
                .findFirst()
                .orElse(null);
    }

    /** A contribuição em texto para a IA, com nomes, ids e anos do acervo. */
    private static String emTexto(Contribuicao c, JsonNode dados, List<Alvo> alvos) {
        StringBuilder t = new StringBuilder("Operação: ").append(c.operacao()).append('\n');
        if (c.operacao().name().equals("VINCULAR_RELACAO")) {
            t.append("Relação proposta: ").append(descrever(alvos.get(0))).append(" -[")
                    .append(dados.path("tipo").asString()).append("]-> ").append(descrever(alvos.get(1))).append('\n');
        } else {
            t.append("Entidade (").append(alvos.get(0).especie()).append("): ").append(dados.toString()).append('\n');
        }
        if (dados.hasNonNull("descricao")) t.append("Descrição: ").append(dados.path("descricao").asString()).append('\n');
        t.append("Fonte informada: ").append(c.fonte());
        return t.toString();
    }

    private static String descrever(Alvo a) {
        return a.nome() + " (" + a.especie() + (a.ano() == null ? "" : ", " + a.ano()) + ")";
    }

    private static Integer inteiro(JsonNode no) {
        return no.isNumber() ? no.asInt() : null;
    }

    /** Ano no começo de uma data do acervo ("1588", "1588-07-29", "-44"). */
    static Integer ano(String data) {
        if (data == null) return null;
        var m = java.util.regex.Pattern.compile("^-?\\d{1,4}").matcher(data.trim());
        return m.find() ? Integer.valueOf(m.group()) : null;
    }

    /** Causa da falha em palavras do curador. */
    static String explicar(RuntimeException e) {
        if (e instanceof NoCredentialsException || e instanceof CredentialResolutionException
                || e instanceof UnauthorizedException || e instanceof PermissionDeniedException) {
            return SEM_CREDENCIAL;
        }
        if (e instanceof UncheckedIOException || e instanceof AnthropicIoException) {
            return SEM_CONEXAO;
        }
        if (e instanceof RateLimitException || e instanceof OverloadedException
                || e instanceof ServiceUnavailableException) {
            return IA_OCUPADA;
        }
        if (e instanceof IllegalStateException && JuizClaude.RECUSA.equals(e.getMessage())) {
            return RECUSOU;
        }
        return FALHA_GERAL;
    }
}
