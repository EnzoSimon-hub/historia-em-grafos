package br.historiaemgrafos.api.erro;

import java.util.List;

/** O pedido é válido, mas conflita com o que já está gravado (ex.: login em uso). Vira 409. */
public class ConflitoException extends RuntimeException {

    private final List<ErroDeCampo> erros;

    public ConflitoException(String detalhe) {
        this(detalhe, List.of());
    }

    public ConflitoException(String detalhe, List<ErroDeCampo> erros) {
        super(detalhe);
        this.erros = List.copyOf(erros);
    }

    public List<ErroDeCampo> getErros() {
        return erros;
    }
}
