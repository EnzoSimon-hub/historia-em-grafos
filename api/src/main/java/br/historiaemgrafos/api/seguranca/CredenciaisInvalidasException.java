package br.historiaemgrafos.api.seguranca;

/** Usuário ou senha não conferem. Vira 401 (sem dizer qual dos dois estava errado). */
public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException() {
        super("Usuário ou senha incorretos.");
    }
}
