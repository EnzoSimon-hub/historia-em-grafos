package br.historiaemgrafos.api.auditoria;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * O Wikidata de verdade: busca por nome (wbsearchentities, pt e depois en) e consultas
 * SPARQL para filtrar pela espécie e buscar as afirmações. Tudo passa pelo cache em disco.
 */
public class WikidataHttp implements FonteWikidata {

    static final String BUSCA = "https://www.wikidata.org/w/api.php?action=wbsearchentities&type=item&format=json&limit=10";
    static final String SPARQL = "https://query.wikidata.org/sparql?format=json&query=";
    static final String AGENTE = "historia-em-grafos/1.0 (projeto academico)";
    private static final int MAX_AFIRMACOES = 40;

    /** Classes aceitas para cada espécie do acervo (o item precisa ser instância de uma delas ou de subclasse). */
    private static final Map<String, String> CLASSES = Map.of(
            "Personagem", "wd:Q5",
            "Evento", "wd:Q1190554 wd:Q1656682 wd:Q13418847",
            "Local", "wd:Q2221906 wd:Q56061 wd:Q7275 wd:Q6256 wd:Q486972 wd:Q82794 wd:Q3024240");

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private final CacheEmDisco cache;
    private final JsonMapper json;

    public WikidataHttp(CacheEmDisco cache, JsonMapper json) {
        this.cache = cache;
        this.json = json;
    }

    @Override
    public List<Candidato> buscar(String nome, String especie) {
        Set<String> ids = new LinkedHashSet<>();
        for (String idioma : List.of("pt", "en")) {
            JsonNode r = get(BUSCA + "&language=" + idioma + "&uselang=" + idioma + "&search=" + codificar(nome));
            for (JsonNode item : r.path("search")) {
                ids.add(item.path("id").asString());
            }
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        String valores = ids.stream().map(id -> "wd:" + id).collect(Collectors.joining(" "));
        String caminho = "Personagem".equals(especie) ? "wdt:P31" : "wdt:P31/wdt:P279*";
        String consulta = """
                SELECT ?item (SAMPLE(?rotulo) AS ?r) (SAMPLE(?desc) AS ?d)
                       (MIN(YEAR(?ini)) AS ?anoIni) (MIN(YEAR(?fim)) AS ?anoFim) WHERE {
                  VALUES ?item { %s }
                  VALUES ?classe { %s }
                  ?item %s ?classe .
                  OPTIONAL { ?item rdfs:label ?rotulo FILTER(LANG(?rotulo) = "pt") }
                  OPTIONAL { ?item schema:description ?desc FILTER(LANG(?desc) = "pt") }
                  OPTIONAL { ?item wdt:P569|wdt:P580|wdt:P585|wdt:P571 ?ini }
                  OPTIONAL { ?item wdt:P570|wdt:P582|wdt:P576 ?fim }
                } GROUP BY ?item""".formatted(valores, CLASSES.getOrDefault(especie, "wd:Q35120"), caminho);
        Map<String, Candidato> porId = new LinkedHashMap<>();
        for (JsonNode linha : sparql(consulta)) {
            String qid = qid(linha.path("item").path("value").asString());
            porId.put(qid, new Candidato(qid, texto(linha, "r"), texto(linha, "d"), ano(linha, "anoIni"), ano(linha, "anoFim")));
        }
        /* Mantém a ordem de relevância da busca. */
        List<Candidato> candidatos = new ArrayList<>();
        for (String id : ids) {
            if (porId.containsKey(id)) candidatos.add(porId.get(id));
        }
        return candidatos;
    }

    @Override
    public List<Afirmacao> afirmacoes(String qidA, String qidB, List<String> propriedades) {
        Map<String, Afirmacao> unicas = new LinkedHashMap<>();
        /* Primeiro as afirmações diretas entre as duas pontas: são as que mais decidem e não podem ser cortadas. */
        if (qidB != null) {
            coletar(unicas, """
                    VALUES (?s ?o) { (wd:%1$s wd:%2$s) (wd:%2$s wd:%1$s) }
                    ?s ?p ?st . ?prop wikibase:claim ?p ; wikibase:statementProperty ?ps . ?st ?ps ?o ."""
                    .formatted(qidA, qidB));
        }
        if (!propriedades.isEmpty()) {
            String sujeitos = qidB == null ? "wd:" + qidA : "wd:" + qidA + " wd:" + qidB;
            String props = propriedades.stream().map(p -> "wd:" + p).collect(Collectors.joining(" "));
            coletar(unicas, """
                    VALUES ?s { %s } VALUES ?prop { %s }
                    ?prop wikibase:claim ?p ; wikibase:statementProperty ?ps . ?s ?p ?st . ?st ?ps ?o ."""
                    .formatted(sujeitos, props));
        }
        return unicas.values().stream().limit(MAX_AFIRMACOES).toList();
    }

    private void coletar(Map<String, Afirmacao> unicas, String padrao) {
        String consulta = """
                SELECT ?s ?sLabel ?prop ?propLabel ?o ?oLabel ?refLabel ?url WHERE {
                  %s
                  OPTIONAL { ?st prov:wasDerivedFrom ?r .
                             OPTIONAL { ?r pr:P248 ?ref } OPTIONAL { ?r pr:P854 ?url } }
                  SERVICE wikibase:label { bd:serviceParam wikibase:language "pt,en". }
                } LIMIT 200""".formatted(padrao);
        for (JsonNode linha : sparql(consulta)) {
            String sujeito = linha.path("s").path("value").asString();
            String prop = qid(linha.path("prop").path("value").asString());
            JsonNode o = linha.path("o");
            String valor = "uri".equals(o.path("type").asString()) ? texto(linha, "oLabel") : data(o.path("value").asString());
            String chave = sujeito + prop + valor;
            Afirmacao nova = new Afirmacao(texto(linha, "sLabel"), prop, texto(linha, "propLabel"), valor,
                    referencia(linha), "https://www.wikidata.org/wiki/" + qid(sujeito));
            Afirmacao existente = unicas.get(chave);
            if (existente == null || (existente.referencia() == null && nova.referencia() != null)) {
                unicas.put(chave, nova);
            }
        }
    }

    private JsonNode sparql(String consulta) {
        return get(SPARQL + codificar(consulta)).path("results").path("bindings");
    }

    private JsonNode get(String url) {
        String corpo = cache.obter(url, () -> baixar(url));
        return json.readTree(corpo);
    }

    private String baixar(String url) {
        HttpRequest pedido = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                .header("User-Agent", AGENTE).header("Accept", "application/json").GET().build();
        try {
            HttpResponse<String> resposta = http.send(pedido, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resposta.statusCode() != 200) {
                throw new IOException("Wikidata respondeu " + resposta.statusCode());
            }
            return resposta.body();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new UncheckedIOException(new IOException("consulta interrompida"));
        }
    }

    private static String referencia(JsonNode linha) {
        String fonte = texto(linha, "refLabel");
        String url = texto(linha, "url");
        if (fonte != null && url != null) return fonte + " (" + url + ")";
        return fonte != null ? fonte : url;
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8);
    }

    private static String qid(String uri) {
        return uri.substring(uri.lastIndexOf('/') + 1);
    }

    /** "1491-06-28T00:00:00Z" → "1491-06-28"; outros literais ficam como vieram. */
    private static String data(String literal) {
        return literal.matches("-?\\d{1,4}-\\d\\d-\\d\\dT.*") ? literal.substring(0, literal.indexOf('T')) : literal;
    }

    private static String texto(JsonNode linha, String campo) {
        JsonNode v = linha.path(campo).path("value");
        return v.isMissingNode() || v.asString().isBlank() ? null : v.asString();
    }

    private static Integer ano(JsonNode linha, String campo) {
        String v = texto(linha, campo);
        try {
            return v == null ? null : Integer.valueOf(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
