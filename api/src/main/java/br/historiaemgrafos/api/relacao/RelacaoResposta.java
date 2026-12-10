package br.historiaemgrafos.api.relacao;

/** Uma relação nas respostas da API: de quem parte, o tipo, a quem chega, a descrição, a fonte e quem gravou. */
public record RelacaoResposta(Ponta origem, String tipo, Ponta destino, String descricao, String fonte, String autor) {
}
