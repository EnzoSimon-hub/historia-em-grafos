package br.historiaemgrafos.api;

import br.historiaemgrafos.api.carga.CargaInicial;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.neo4j.Neo4jContainer;

/**
 * Base dos testes de integração: sobe a aplicação inteira contra um Neo4j real,
 * criado pelo Testcontainers num contêiner Docker descartável.
 *
 * O contêiner é iniciado uma única vez para toda a suíte (e removido pelo
 * Testcontainers ao final). Com @Container, ele pararia ao fim da primeira classe
 * de teste, enquanto o Spring reaproveitaria o contexto apontando para a porta antiga.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class TesteDeIntegracao {

    @ServiceConnection
    static final Neo4jContainer NEO4J = new Neo4jContainer("neo4j:5");

    static {
        NEO4J.start();
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected Neo4jClient neo4j;

    @Autowired
    protected CargaInicial cargaInicial;

    /** Cada teste começa com o acervo de exemplo intacto: apaga tudo (nós e arestas) e recarrega. */
    @BeforeEach
    protected void restaurarAcervo() {
        neo4j.query("MATCH (n) DETACH DELETE n").run();
        cargaInicial.carregarSeVazio();
    }
}
