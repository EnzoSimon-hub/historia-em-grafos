package br.historiaemgrafos.api.relacao;

import br.historiaemgrafos.api.erro.DadosInvalidosException;
import br.historiaemgrafos.api.erro.ErroDeCampo;
import br.historiaemgrafos.api.erro.RecursoNaoEncontradoException;
import br.historiaemgrafos.api.validacao.ValidadorDeCampos;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Regras das relações (proposta, operações O8 e O9).
 *
 * A validação vai em três passos, do mais barato ao que precisa do banco:
 *   1. os campos (obrigatórios, tamanho, tipo conhecido, origem diferente do destino) → 400;
 *   2. as duas entidades existem → senão 404;
 *   3. o catálogo permite esse tipo entre essas espécies → senão 400 no campo "tipo".
 */
@Service
public class RelacaoService {

    /** Resultado de um PUT: a relação gravada e se ela é nova (201) ou já existia (200). */
    public record Gravacao(RelacaoResposta relacao, boolean criada) {
    }

    private final RelacaoRepository repository;
    private final ValidadorDeCampos validador;

    public RelacaoService(RelacaoRepository repository, ValidadorDeCampos validador) {
        this.repository = repository;
        this.validador = validador;
    }

    public List<TipoDeRelacao> tipos() {
        return Catalogo.regras().stream().map(TipoDeRelacao::de).toList();
    }

    /** Todas as relações; com {@code entidade}, só as que tocam nela. */
    public List<RelacaoResposta> listar(String entidade) {
        if (entidade == null || entidade.isBlank()) {
            return repository.todas();
        }
        String id = entidade.trim();
        repository.entidade(id).orElseThrow(() -> RecursoNaoEncontradoException.entidade(id));
        return repository.daEntidade(id);
    }

    public Gravacao vincular(RelacaoEntrada entrada, String autor) {
        RegraDoCatalogo regra = regraValida(entrada);
        boolean criada = repository.vincular(entrada.origem(), regra, entrada.destino(), entrada.descricao(),
                entrada.fonte(), autor);
        RelacaoResposta gravada = repository.buscar(entrada.origem(), regra, entrada.destino()).orElseThrow();
        return new Gravacao(gravada, criada);
    }

    /** A relação deste trio, se existir. Valida o trio como no vínculo (400/404). */
    public java.util.Optional<RelacaoResposta> buscar(String origem, String tipo, String destino) {
        RelacaoEntrada entrada = new RelacaoEntrada(origem, tipo, destino, null, null);
        RegraDoCatalogo regra = regraValida(entrada);
        return repository.buscar(entrada.origem(), regra, entrada.destino());
    }

    public void desvincular(String origem, String tipo, String destino) {
        RelacaoEntrada entrada = new RelacaoEntrada(origem, tipo, destino, null, null);
        RegraDoCatalogo regra = regraValida(entrada);
        if (!repository.desvincular(entrada.origem(), regra, entrada.destino())) {
            throw RecursoNaoEncontradoException.relacao(entrada.origem(), entrada.tipo(), entrada.destino());
        }
    }

    private RegraDoCatalogo regraValida(RelacaoEntrada entrada) {
        validador.validar(entrada, RelacaoEntrada.ORDEM, errosExtras(entrada));

        Ponta origem = repository.entidade(entrada.origem())
                .orElseThrow(() -> RecursoNaoEncontradoException.entidade(entrada.origem()));
        Ponta destino = repository.entidade(entrada.destino())
                .orElseThrow(() -> RecursoNaoEncontradoException.entidade(entrada.destino()));

        return Catalogo.regraPara(entrada.tipo(), origem.entidade(), destino.entidade())
                .orElseThrow(() -> new DadosInvalidosException(List.of(
                        new ErroDeCampo("tipo", parNaoPermitido(entrada.tipo(), origem, destino)))));
    }

    /** Regras que as anotações de RelacaoEntrada não expressam. */
    private static Map<String, String> errosExtras(RelacaoEntrada entrada) {
        Map<String, String> erros = new LinkedHashMap<>();
        if (entrada.tipo() != null && !entrada.tipo().isBlank() && !Catalogo.conhece(entrada.tipo())) {
            erros.put("tipo", "não está no catálogo de relações");
        }
        if (entrada.origem() != null && !entrada.origem().isBlank() && entrada.origem().equals(entrada.destino())) {
            erros.put("destino", "deve ser diferente da origem");
        }
        return erros;
    }

    /** "GOVERNOU liga Personagem → Personagem ou Personagem → Local, não Evento → Local" */
    private static String parNaoPermitido(String tipo, Ponta origem, Ponta destino) {
        String aceitos = Catalogo.regrasDo(tipo).stream()
                .map(r -> r.origem() + " → " + r.destino())
                .collect(Collectors.joining(" ou "));
        return tipo + " liga " + aceitos + ", não " + origem.entidade() + " → " + destino.entidade();
    }
}
