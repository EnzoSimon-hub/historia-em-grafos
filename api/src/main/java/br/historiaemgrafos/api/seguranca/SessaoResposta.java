package br.historiaemgrafos.api.seguranca;

import java.time.Instant;

/** Resposta do login: quem entrou, o token para as próximas escritas e até quando ele vale. */
public record SessaoResposta(String usuario, String token, Instant expiraEm) {
}
