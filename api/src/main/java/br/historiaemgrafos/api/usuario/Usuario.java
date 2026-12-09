package br.historiaemgrafos.api.usuario;

import java.time.Instant;

/** Nó :Usuario. O login é a identidade (único, sempre em minúsculas); a senha fica só como hash BCrypt. */
public record Usuario(String login, String nome, String hashSenha, Papel papel, Instant criadoEm) {
}
