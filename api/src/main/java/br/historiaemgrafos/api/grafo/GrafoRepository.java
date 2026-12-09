package br.historiaemgrafos.api.grafo;

import br.historiaemgrafos.api.relacao.Catalogo;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lê todos os nós e todas as arestas do acervo em duas consultas. */
@Repository
public class GrafoRepository {

    /** Atributos que cada espécie leva no nó, além de id e nome (null quando não preenchido). */
    private static final Map<String, List<String>> ATRIBUTOS = Map.of(
            "Personagem", List.of("dinastia", "nascimento", "morte", "regiao", "fonte", "autor"),
            "Evento", List.of("data", "descricao", "fonte", "autor"),
            "Local", List.of("tipo", "descricao", "fonte", "autor"));

    private final Neo4jClient neo4j;

    public GrafoRepository(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    /** Personagens, depois eventos, depois locais; cada grupo por id. */
    public List<GrafoResposta.No> nos() {
        return neo4j.query("""
                        MATCH (n) WHERE n:Personagem OR n:Evento OR n:Local
                        WITH n, head([rotulo IN labels(n) WHERE rotulo IN ['Personagem', 'Evento', 'Local']]) AS entidade
                        RETURN n.id AS id, entidade, n.nome AS nome, properties(n) AS propriedades
                        ORDER BY CASE entidade WHEN 'Personagem' THEN 0 WHEN 'Evento' THEN 1 ELSE 2 END, n.id""")
                .fetch().all().stream()
                .map(GrafoRepository::no)
                .toList();
    }

    public List<GrafoResposta.Aresta> arestas() {
        return neo4j.query("MATCH (a)-[r:" + Catalogo.TODAS_AS_ARESTAS + "]->(b) "
                        + "RETURN a.id AS origem, coalesce(r.tipo, type(r)) AS tipo, b.id AS destino, "
                        + "r.descricao AS descricao, r.fonte AS fonte, r.autor AS autor ORDER BY origem, tipo, destino")
                .fetch().all().stream()
                .map(l -> new GrafoResposta.Aresta(texto(l, "origem"), texto(l, "tipo"), texto(l, "destino"),
                        texto(l, "descricao"), texto(l, "fonte"), texto(l, "autor")))
                .toList();
    }

    private static GrafoResposta.No no(Map<String, Object> linha) {
        String entidade = texto(linha, "entidade");
        Map<?, ?> propriedades = (Map<?, ?>) linha.get("propriedades");
        Map<String, Object> atributos = new LinkedHashMap<>();
        for (String atributo : ATRIBUTOS.get(entidade)) {
            atributos.put(atributo, propriedades.get(atributo));
        }
        return new GrafoResposta.No(texto(linha, "id"), entidade, texto(linha, "nome"), atributos);
    }

    private static String texto(Map<String, Object> linha, String coluna) {
        Object valor = linha.get(coluna);
        return valor == null ? null : valor.toString();
    }
}
