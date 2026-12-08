package br.historiaemgrafos.api.relacao;

/** Um item de GET /api/relacoes/tipos: o tipo e o par de espécies que ele pode ligar. */
public record TipoDeRelacao(String tipo, String origem, String destino) {

    static TipoDeRelacao de(RegraDoCatalogo regra) {
        return new TipoDeRelacao(regra.tipo(), regra.origem(), regra.destino());
    }
}
