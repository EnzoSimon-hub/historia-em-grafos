package br.historiaemgrafos.api.usuario;

import java.time.Instant;

/** Uma pessoa no painel do curador, com o histórico que ajuda a decidir em quem confiar. */
public record PessoaResposta(String login, String nome, Papel papel, int aprovadas, int recusadas, int pendentes,
                             Instant criadoEm) {
}
