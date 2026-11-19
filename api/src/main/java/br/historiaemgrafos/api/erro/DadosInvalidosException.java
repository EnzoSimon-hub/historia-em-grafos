package br.historiaemgrafos.api.erro;

import java.util.List;

/** O corpo foi lido, mas um ou mais campos violam as regras. Vira 400 com a lista de campos. */
public class DadosInvalidosException extends RuntimeException {

    private final List<ErroDeCampo> erros;

    public DadosInvalidosException(List<ErroDeCampo> erros) {
        super("A requisição tem " + erros.size() + " campo(s) inválido(s).");
        this.erros = List.copyOf(erros);
    }

    public List<ErroDeCampo> getErros() {
        return erros;
    }
}
