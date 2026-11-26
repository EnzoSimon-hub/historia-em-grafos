// Esquema do banco da História em Grafos (Neo4j 5) — Etapa 07.
//
// A API executa estas mesmas instruções sozinha ao subir (CargaInicial.RESTRICOES),
// então este arquivo só é necessário para criar o banco à mão ou conferir o esquema.
// Neo4j não tem tabelas: rótulos (:Personagem, :Evento) e tipos de aresta
// (:PARTICIPOU_DA) passam a existir quando o primeiro nó ou aresta é gravado.
// O que se declara antes são as restrições.
//
// Para rodar com o contêiner do docker-compose ligado (na raiz do repositório; funciona
// igual no PowerShell, no cmd e no bash):
//   docker cp docs/banco/esquema.cypher historia-em-grafos-neo4j:/tmp/esquema.cypher
//   docker exec historia-em-grafos-neo4j cypher-shell -u neo4j -p historia-em-grafos -f /tmp/esquema.cypher
// Ou cole as instruções abaixo no Neo4j Browser (http://localhost:7474).

// Id único por rótulo: também cria o índice usado nas buscas por id.
CREATE CONSTRAINT personagem_id IF NOT EXISTS FOR (p:Personagem) REQUIRE p.id IS UNIQUE;
CREATE CONSTRAINT evento_id IF NOT EXISTS FOR (e:Evento) REQUIRE e.id IS UNIQUE;

// Conferência: lista as restrições criadas.
SHOW CONSTRAINTS YIELD name, labelsOrTypes, properties, type;
