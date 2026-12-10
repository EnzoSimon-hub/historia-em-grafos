package br.historiaemgrafos.api.contribuicao;

import br.historiaemgrafos.api.erro.ConflitoException;
import br.historiaemgrafos.api.erro.DadosInvalidosException;
import br.historiaemgrafos.api.erro.ErroDeCampo;
import br.historiaemgrafos.api.erro.RecursoNaoEncontradoException;
import br.historiaemgrafos.api.evento.EventoService;
import br.historiaemgrafos.api.historico.EscritaNoAcervo;
import br.historiaemgrafos.api.historico.Operacao;
import br.historiaemgrafos.api.local.LocalService;
import br.historiaemgrafos.api.personagem.PersonagemService;
import br.historiaemgrafos.api.relacao.RelacaoEntrada;
import br.historiaemgrafos.api.relacao.RelacaoService;
import br.historiaemgrafos.api.usuario.Papel;
import br.historiaemgrafos.api.validacao.ValidadorDeCampos;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.RecordComponent;
import java.time.Clock;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A fila de revisão. Novato propõe (com fonte obrigatória); o curador aprova — e a mudança
 * passa pelo mesmo ponto de escrita de sempre, com o novato como autor — ou recusa com motivo.
 */
@Service
public class ContribuicaoService {

    public static final int LIMITE_DE_PENDENTES = 20;
    static final String JA_DECIDIDA = "Esta contribuição já foi decidida.";

    private final ContribuicaoRepository repository;
    private final EscritaNoAcervo escrita;
    private final PersonagemService personagens;
    private final EventoService eventos;
    private final LocalService locais;
    private final RelacaoService relacoes;
    private final ValidadorDeCampos validador;
    private final ApplicationEventPublisher publicador;
    private final JsonMapper json;
    private final Clock relogio;

    public ContribuicaoService(ContribuicaoRepository repository, EscritaNoAcervo escrita,
                               PersonagemService personagens, EventoService eventos, LocalService locais,
                               RelacaoService relacoes, ValidadorDeCampos validador,
                               ApplicationEventPublisher publicador, JsonMapper json, Clock relogio) {
        this.repository = repository;
        this.escrita = escrita;
        this.personagens = personagens;
        this.eventos = eventos;
        this.locais = locais;
        this.relacoes = relacoes;
        this.validador = validador;
        this.publicador = publicador;
        this.json = json;
        this.relogio = relogio;
    }

    public ContribuicaoResposta propor(ContribuicaoEntrada entrada, String login) {
        Operacao op = entrada.operacao();
        if (op == null || !op.propoe()) {
            throw campo("operacao", op == null ? "é obrigatória" : "não pode ser proposta");
        }
        if (entrada.dados() == null || !entrada.dados().isObject()) {
            throw campo("dados", "é obrigatório");
        }
        Object dados = converter(op, entrada.dados());
        validarComFonte(dados);
        String alvo = conferirAlvo(op, entrada.alvo(), dados);

        if (repository.contar(login, Estado.PENDENTE) >= LIMITE_DE_PENDENTES) {
            throw new ConflitoException("Você já tem " + LIMITE_DE_PENDENTES + " contribuições esperando revisão.");
        }
        Contribuicao nova = new Contribuicao(repository.proximoId(), op, alvo, json.writeValueAsString(dados),
                (String) valor(dados, "fonte"), Estado.PENDENTE, login, relogio.instant(), null, null, null, null);
        repository.inserir(nova);
        publicador.publishEvent(new ContribuicaoProposta(nova.id()));
        return resposta(nova);
    }

    /** Curador vê todas; as demais contas, só as suas. Na fila, o que precisa de atenção vem antes. */
    public List<ContribuicaoResposta> listar(String login, Papel papel, Estado estado) {
        return repository.listar(papel == Papel.CURADOR ? null : login, estado).stream()
                .map(this::resposta)
                .sorted(Comparator.comparingInt((ContribuicaoResposta r) -> Parecer.prioridade(r.parecer()))
                        .thenComparing(ContribuicaoResposta::criadaEm))
                .toList();
    }

    /** Uma contribuição; quem não é curador só enxerga as próprias (as outras dão 404). */
    public ContribuicaoResposta buscar(String id, String login, Papel papel) {
        Contribuicao c = encontrar(id);
        if (papel != Papel.CURADOR && !c.enviadaPor().equals(login)) {
            throw naoEncontrada(id);
        }
        return resposta(c);
    }

    /**
     * Aplica a mudança com o novato como autor. Se a escrita falhar (ex.: o alvo foi excluído
     * nesse meio-tempo), o erro volta ao curador e a contribuição continua pendente.
     */
    public ContribuicaoResposta aprovar(String id, String curador) {
        Contribuicao c = pendente(id);
        escrita.executar(c.operacao(), c.alvo(), json.readTree(c.dados()), c.enviadaPor(), c.id());
        repository.decidir(id, Estado.APROVADA, relogio.instant(), curador, null);
        return resposta(encontrar(id));
    }

    public ContribuicaoResposta recusar(String id, String motivo, String curador) {
        if (motivo == null || motivo.isBlank()) {
            throw campo("motivo", "é obrigatório");
        }
        pendente(id);
        repository.decidir(id, Estado.RECUSADA, relogio.instant(), curador, motivo.trim());
        return resposta(encontrar(id));
    }

    public void salvarParecer(String id, Parecer parecer) {
        repository.salvarParecer(id, json.writeValueAsString(parecer));
    }

    /** Apaga o parecer (a fila volta a mostrar "Auditando…" até o novo sair). */
    public void limparParecer(String id) {
        repository.limparParecer(id);
    }

    public Contribuicao encontrar(String id) {
        return repository.buscar(id).orElseThrow(() -> naoEncontrada(id));
    }

    private Contribuicao pendente(String id) {
        Contribuicao c = encontrar(id);
        if (c.estado() != Estado.PENDENTE) {
            throw new ConflitoException(JA_DECIDIDA);
        }
        return c;
    }

    private Object converter(Operacao op, JsonNode dados) {
        try {
            return escrita.converter(op, dados);
        } catch (JacksonException | IllegalArgumentException e) {
            throw campo("dados", "têm um formato inválido");
        }
    }

    /** Validação dos campos (anotações) + fonte obrigatória, num erro só. */
    private void validarComFonte(Object dados) {
        Map<String, String> extras = new LinkedHashMap<>();
        Object fonte = valor(dados, "fonte");
        if (fonte == null || fonte.toString().isBlank()) {
            extras.put("fonte", "é obrigatória");
        }
        List<String> ordem = Arrays.stream(dados.getClass().getRecordComponents()).map(RecordComponent::getName).toList();
        validador.validar(dados, ordem, extras);
    }

    /** Edição exige alvo existente; relação exige pontas existentes e par permitido no catálogo. */
    private String conferirAlvo(Operacao op, String alvo, Object dados) {
        switch (op) {
            case EDITAR_PERSONAGEM -> personagens.buscar(exigirAlvo(alvo));
            case EDITAR_EVENTO -> eventos.buscar(exigirAlvo(alvo));
            case EDITAR_LOCAL -> locais.buscar(exigirAlvo(alvo));
            case VINCULAR_RELACAO -> {
                RelacaoEntrada r = (RelacaoEntrada) dados;
                relacoes.buscar(r.origem(), r.tipo(), r.destino());
                return EscritaNoAcervo.trio(r);
            }
            default -> {
                return null;
            }
        }
        return alvo;
    }

    private static String exigirAlvo(String alvo) {
        if (alvo == null) {
            throw campo("alvo", "é obrigatório");
        }
        return alvo;
    }

    private ContribuicaoResposta resposta(Contribuicao c) {
        return new ContribuicaoResposta(c.id(), c.operacao(), c.alvo(), json.readTree(c.dados()), c.fonte(),
                c.estado(), c.enviadaPor(), repository.contar(c.enviadaPor(), Estado.APROVADA),
                repository.contar(c.enviadaPor(), Estado.RECUSADA), atual(c), c.criadaEm(), c.decididaEm(),
                c.decididaPor(), c.motivo(), c.parecer() == null ? null : json.readValue(c.parecer(), Parecer.class));
    }

    /** Estado atual do alvo, para o revisor comparar com o proposto (null se não houver). */
    private Object atual(Contribuicao c) {
        try {
            return switch (c.operacao()) {
                case EDITAR_PERSONAGEM -> personagens.buscar(c.alvo());
                case EDITAR_EVENTO -> eventos.buscar(c.alvo());
                case EDITAR_LOCAL -> locais.buscar(c.alvo());
                case VINCULAR_RELACAO -> {
                    String[] t = EscritaNoAcervo.pontas(c.alvo(), 3);
                    yield relacoes.buscar(t[0], t[1], t[2]).orElse(null);
                }
                default -> null;
            };
        } catch (RecursoNaoEncontradoException | DadosInvalidosException e) {
            return null;
        }
    }

    private static Object valor(Object registro, String campo) {
        try {
            for (RecordComponent c : registro.getClass().getRecordComponents()) {
                if (c.getName().equals(campo)) return c.getAccessor().invoke(registro);
            }
            return null;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static DadosInvalidosException campo(String campo, String mensagem) {
        return new DadosInvalidosException(List.of(new ErroDeCampo(campo, mensagem)));
    }

    private static RecursoNaoEncontradoException naoEncontrada(String id) {
        return new RecursoNaoEncontradoException("Não existe contribuição com id " + id + ".");
    }
}
