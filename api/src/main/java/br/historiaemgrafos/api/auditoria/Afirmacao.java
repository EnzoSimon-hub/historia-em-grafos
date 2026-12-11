package br.historiaemgrafos.api.auditoria;

/**
 * Uma afirmação do Wikidata: "sujeito — propriedade — valor", com a referência que o
 * próprio Wikidata traz (stated in / reference URL), quando houver.
 */
public record Afirmacao(String sujeito, String propriedade, String rotuloPropriedade, String valor,
                        String referencia, String url) {

    public String emTexto() {
        return sujeito + " — " + rotuloPropriedade + " — " + valor;
    }

    /** Para a IA: parentesco em frase, porque "A — pai — B" dá para ler nos dois sentidos. */
    String paraIa() {
        return switch (propriedade) {
            case "P22" -> "O pai de " + sujeito + " é " + valor;
            case "P40" -> valor + " é filho ou filha de " + sujeito;
            default -> emTexto();
        };
    }
}
