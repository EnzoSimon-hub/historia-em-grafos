package br.historiaemgrafos.api.carga;

import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Registra no próprio banco que uma parte do acervo de exemplo já foi tratada, com um nó de
 * controle (:CargaInicial {acervo}). Sem esse registro, apagar todos os eventos pela API e
 * reiniciar faria a carga gravá-los de novo, como se a exclusão não tivesse persistido.
 */
@Component
public class MarcadorDeCarga {

    private final Neo4jClient neo4j;

    public MarcadorDeCarga(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    public boolean jaCarregado(String acervo) {
        return neo4j.query("MATCH (c:CargaInicial {acervo: $acervo}) RETURN count(c) > 0")
                .bindAll(Map.of("acervo", acervo))
                .fetchAs(Boolean.class).one().orElse(false);
    }

    public void marcar(String acervo) {
        neo4j.query("MERGE (c:CargaInicial {acervo: $acervo}) ON CREATE SET c.em = datetime()")
                .bindAll(Map.of("acervo", acervo))
                .run();
    }
}
