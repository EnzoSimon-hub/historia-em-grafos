package br.historiaemgrafos.api.erro;

/** O que a URL aponta não existe no banco. Vira 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }

    public static RecursoNaoEncontradoException personagem(String id) {
        return new RecursoNaoEncontradoException("Não existe personagem com id " + id + ".");
    }

    public static RecursoNaoEncontradoException evento(String id) {
        return new RecursoNaoEncontradoException("Não existe evento com id " + id + ".");
    }

    public static RecursoNaoEncontradoException participacao(String personagemId, String eventoId) {
        return new RecursoNaoEncontradoException(
                "O personagem " + personagemId + " não participa do evento " + eventoId + ".");
    }
}
