package br.historiaemgrafos.api.seguranca;

import java.time.Instant;

/** Um token emitido e o instante em que ele deixa de valer. */
public record Sessao(String token, Instant expiraEm) {
}
