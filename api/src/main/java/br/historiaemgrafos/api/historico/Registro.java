package br.historiaemgrafos.api.historico;

import java.time.Instant;

/**
 * Nó :Registro: uma escrita que deu certo, com o estado do alvo antes e depois (JSON das
 * respostas da API; null quando não existia ou deixou de existir). É o que permite desfazer.
 */
public record Registro(String id, Instant quando, Operacao operacao, String alvo, String antes, String depois,
                       String login, String contribuicao, boolean desfeito) {
}
