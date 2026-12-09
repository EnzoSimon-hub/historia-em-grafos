package br.historiaemgrafos.api.participacao;

/** A entidade na outra ponta da aresta PARTICIPOU_DA, com a descrição gravada na própria aresta. */
public record Vinculo<T>(T entidade, String descricao, String fonte, String autor) {
}
