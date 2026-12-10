package br.historiaemgrafos.api.historico;

import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Nós :Registro, ligados a quem escreveu (FEITO_POR) e, se veio de uma aprovação,
 * à contribuição (VEIO_DE). Login e id da contribuição ficam também como propriedades,
 * para as consultas não dependerem dos nós ligados.
 */
@Repository
public class HistoricoRepository {

    private static final String COLUNAS = """
             RETURN r.id AS id, r.quando AS quando, r.operacao AS operacao, r.alvo AS alvo,
                    r.antes AS antes, r.depois AS depois, r.login AS login,
                    r.contribuicao AS contribuicao, r.desfeito AS desfeito""";

    private final Neo4jClient neo4j;

    public HistoricoRepository(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    public Registro registrar(Instant quando, Operacao operacao, String alvo, String antes, String depois,
                              String login, String contribuicao) {
        Long maior = neo4j.query("MATCH (r:Registro) RETURN max(toInteger(substring(r.id, 4)))")
                .fetchAs(Long.class).one().orElse(null);
        String id = String.format("REG-%04d", (maior == null ? 0 : maior) + 1);
        Map<String, Object> p = new HashMap<>();
        p.put("id", id);
        p.put("quando", quando.toString());
        p.put("operacao", operacao.name());
        p.put("alvo", alvo);
        p.put("antes", antes);
        p.put("depois", depois);
        p.put("login", login);
        p.put("contribuicao", contribuicao);
        neo4j.query("""
                        CREATE (r:Registro {id: $id, quando: $quando, operacao: $operacao, alvo: $alvo,
                                            antes: $antes, depois: $depois, login: $login,
                                            contribuicao: $contribuicao, desfeito: false})
                        WITH r
                        OPTIONAL MATCH (u:Usuario {login: $login})
                        FOREACH (_ IN CASE WHEN u IS NULL THEN [] ELSE [1] END | CREATE (r)-[:FEITO_POR]->(u))
                        WITH r
                        OPTIONAL MATCH (c:Contribuicao {id: $contribuicao})
                        FOREACH (_ IN CASE WHEN c IS NULL THEN [] ELSE [1] END | CREATE (r)-[:VEIO_DE]->(c))""")
                .bindAll(p).run();
        return new Registro(id, quando, operacao, alvo, antes, depois, login, contribuicao, false);
    }

    /** Registros de uma pessoa, do mais novo para o mais antigo. */
    public List<Registro> doUsuario(String login) {
        return neo4j.query("MATCH (r:Registro {login: $login})" + COLUNAS + " ORDER BY r.id DESC")
                .bindAll(Map.of("login", login))
                .fetch().all().stream().map(HistoricoRepository::linha).toList();
    }

    public List<Registro> todos() {
        return neo4j.query("MATCH (r:Registro)" + COLUNAS + " ORDER BY r.id DESC")
                .fetch().all().stream().map(HistoricoRepository::linha).toList();
    }

    public void marcarDesfeito(String id) {
        neo4j.query("MATCH (r:Registro {id: $id}) SET r.desfeito = true").bindAll(Map.of("id", id)).run();
    }

    private static Registro linha(Map<String, Object> l) {
        return new Registro((String) l.get("id"), Instant.parse((String) l.get("quando")),
                Operacao.valueOf((String) l.get("operacao")), (String) l.get("alvo"), (String) l.get("antes"),
                (String) l.get("depois"), (String) l.get("login"), (String) l.get("contribuicao"),
                Boolean.TRUE.equals(l.get("desfeito")));
    }
}
