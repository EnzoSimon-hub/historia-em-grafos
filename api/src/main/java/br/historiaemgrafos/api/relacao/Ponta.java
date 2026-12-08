package br.historiaemgrafos.api.relacao;

/** Uma das pontas de uma relação: qual entidade é, como se chama e de que espécie é. */
public record Ponta(String id, String nome, String entidade) {
}
