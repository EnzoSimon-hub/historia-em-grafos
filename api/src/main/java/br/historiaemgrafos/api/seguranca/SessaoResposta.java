package br.historiaemgrafos.api.seguranca;

import br.historiaemgrafos.api.usuario.Papel;

import java.time.Instant;

/** Resposta do login: quem entrou, com que papel, o token das próximas escritas e até quando ele vale. */
public record SessaoResposta(String usuario, String nome, Papel papel, String token, Instant expiraEm) {
}
