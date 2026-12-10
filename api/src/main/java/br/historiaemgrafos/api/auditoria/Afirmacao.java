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
}
