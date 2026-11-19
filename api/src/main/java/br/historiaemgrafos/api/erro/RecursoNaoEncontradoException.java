package br.historiaemgrafos.api.erro;

/** O id pedido na URL não corresponde a nenhum personagem. Vira 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String id) {
        super("Não existe personagem com id " + id + ".");
    }
}
