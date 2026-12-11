package br.historiaemgrafos.api.configuracao;

/** Resposta do POST /api/configuracoes/credencial/teste: o estado e a frase para o curador. */
public record CredencialResposta(String estado, String mensagem) {
}
