package br.historiaemgrafos.api.relacao;

/**
 * Uma linha do catálogo: o tipo de relação, de que espécie de entidade ela parte,
 * a que espécie chega e em que aresta do Neo4j ela é gravada.
 *
 * Ex.: GOVERNOU de Personagem para Local fica na aresta LIGADO_A_LOCAL {tipo: "GOVERNOU"}.
 */
public record RegraDoCatalogo(String tipo, String origem, String destino, String aresta) {

    /**
     * RELACIONADO_A e LIGADO_A_LOCAL juntam vários tipos, então guardam o tipo como propriedade.
     * PARTICIPOU_DA, HOUVE_A e CONTEM são o próprio tipo e não precisam dessa propriedade.
     */
    public boolean guardaTipo() {
        return Catalogo.RELACIONADO_A.equals(aresta) || Catalogo.LIGADO_A_LOCAL.equals(aresta);
    }
}
