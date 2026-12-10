package br.historiaemgrafos.api.historico;

/** Toda forma de escrever no acervo. Cada escrita gravada vira um {@link Registro} com esta operação. */
public enum Operacao {
    CRIAR_PERSONAGEM, EDITAR_PERSONAGEM, EXCLUIR_PERSONAGEM,
    CRIAR_EVENTO, EDITAR_EVENTO, EXCLUIR_EVENTO,
    CRIAR_LOCAL, EDITAR_LOCAL, EXCLUIR_LOCAL,
    VINCULAR_RELACAO, DESVINCULAR_RELACAO,
    VINCULAR_PARTICIPACAO, DESVINCULAR_PARTICIPACAO;

    /**
     * Pode ser proposta por um novato (vai para a fila)? Só criar, editar e ligar relações.
     * Exclusões não: são a operação mais destrutiva e ficam com confiável e curador.
     * Participação em evento é proposta como relação PARTICIPOU_DA.
     */
    public boolean propoe() {
        return name().startsWith("CRIAR_") || name().startsWith("EDITAR_") || this == VINCULAR_RELACAO;
    }

    /** Exclusões e desvínculos não trazem informação nova, então não pedem fonte. */
    public boolean pedeFonte() {
        return !name().startsWith("EXCLUIR_") && !name().startsWith("DESVINCULAR_");
    }
}
