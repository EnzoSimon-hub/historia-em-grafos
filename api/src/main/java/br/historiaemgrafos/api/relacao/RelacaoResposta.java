package br.historiaemgrafos.api.relacao;

/** Uma relação nas respostas da API: de quem parte, o tipo, a quem chega e a descrição. */
public record RelacaoResposta(Ponta origem, String tipo, Ponta destino, String descricao) {
}
