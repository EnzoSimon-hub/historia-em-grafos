package br.historiaemgrafos.api.erro;

/** Um campo inválido e o motivo, como aparece na lista "erros" da resposta 400. */
public record ErroDeCampo(String campo, String mensagem) {
}
