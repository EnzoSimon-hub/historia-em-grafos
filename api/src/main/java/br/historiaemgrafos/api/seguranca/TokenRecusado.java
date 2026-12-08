package br.historiaemgrafos.api.seguranca;

/** O token não serve: venceu, ou não foi esta API que o assinou (ou veio malformado). */
public class TokenRecusado extends RuntimeException {

    public enum Motivo { VENCIDO, INVALIDO }

    private final Motivo motivo;

    public TokenRecusado(Motivo motivo, Throwable causa) {
        super(motivo == Motivo.VENCIDO ? "Token vencido." : "Token inválido.", causa);
        this.motivo = motivo;
    }

    public Motivo motivo() {
        return motivo;
    }
}
