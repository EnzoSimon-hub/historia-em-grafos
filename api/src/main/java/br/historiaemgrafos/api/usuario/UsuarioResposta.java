package br.historiaemgrafos.api.usuario;

/** Usuário nas respostas da API: nunca leva a senha nem o hash. */
public record UsuarioResposta(String login, String nome, Papel papel) {

    public static UsuarioResposta de(Usuario u) {
        return new UsuarioResposta(u.login(), u.nome(), u.papel());
    }
}
