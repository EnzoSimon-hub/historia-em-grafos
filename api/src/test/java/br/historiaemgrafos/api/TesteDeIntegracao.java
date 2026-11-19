package br.historiaemgrafos.api;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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
}
