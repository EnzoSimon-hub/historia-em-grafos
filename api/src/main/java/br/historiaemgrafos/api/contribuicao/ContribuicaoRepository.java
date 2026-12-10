package br.historiaemgrafos.api.contribuicao;

import br.historiaemgrafos.api.historico.Operacao;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Nós :Contribuicao, ligados a quem enviou (ENVIADA_POR) e a quem decidiu (DECIDIDA_POR). */
@Repository
public class ContribuicaoRepository {

    private static final String COLUNAS = """
             RETURN c.id AS id, c.operacao AS operacao, c.alvo AS alvo, c.dados AS dados, c.fonte AS fonte,
                    c.estado AS estado, c.enviadaPor AS enviadaPor, c.criadaEm AS criadaEm,
                    c.decididaEm AS decididaEm, c.decididaPor AS decididaPor, c.motivo AS motivo,
                    c.parecer AS parecer""";

    private final Neo4jClient neo4j;

    public ContribuicaoRepository(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    public String proximoId() {
        Long maior = neo4j.query("MATCH (c:Contribuicao) RETURN max(toInteger(substring(c.id, 4)))")
                .fetchAs(Long.class).one().orElse(null);
        return String.format("CON-%04d", (maior == null ? 0 : maior) + 1);
    }

    public void inserir(Contribuicao c) {
        Map<String, Object> p = new HashMap<>();
        p.put("id", c.id());
        p.put("operacao", c.operacao().name());
        p.put("alvo", c.alvo());
        p.put("dados", c.dados());
        p.put("fonte", c.fonte());
        p.put("estado", c.estado().name());
        p.put("enviadaPor", c.enviadaPor());
        p.put("criadaEm", c.criadaEm().toString());
        neo4j.query("""
                        MATCH (u:Usuario {login: $enviadaPor})
                        CREATE (c:Contribuicao {id: $id, operacao: $operacao, alvo: $alvo, dados: $dados,
                                                fonte: $fonte, estado: $estado, enviadaPor: $enviadaPor,
                                                criadaEm: $criadaEm})-[:ENVIADA_POR]->(u)""")
                .bindAll(p).run();
    }

    public Optional<Contribuicao> buscar(String id) {
        return neo4j.query("MATCH (c:Contribuicao {id: $id})" + COLUNAS)
                .bindAll(Map.of("id", id)).fetch().one().map(ContribuicaoRepository::linha);
    }

    /** Todas (login null) ou só as de uma pessoa; estado null = qualquer. Por data de envio. */
    public List<Contribuicao> listar(String login, Estado estado) {
        Map<String, Object> p = new HashMap<>();
        p.put("login", login);
        p.put("estado", estado == null ? null : estado.name());
        return neo4j.query("""
                        MATCH (c:Contribuicao)
                        WHERE ($login IS NULL OR c.enviadaPor = $login) AND ($estado IS NULL OR c.estado = $estado)
                        """ + COLUNAS + " ORDER BY c.criadaEm, c.id")
                .bindAll(p).fetch().all().stream().map(ContribuicaoRepository::linha).toList();
    }

    public int contar(String login, Estado estado) {
        return neo4j.query("MATCH (c:Contribuicao {enviadaPor: $login, estado: $estado}) RETURN count(c)")
                .bindAll(Map.of("login", login, "estado", estado.name()))
                .fetchAs(Long.class).one().orElse(0L).intValue();
    }

    public void decidir(String id, Estado estado, Instant quando, String curador, String motivo) {
        Map<String, Object> p = new HashMap<>();
        p.put("id", id);
        p.put("estado", estado.name());
        p.put("quando", quando.toString());
        p.put("curador", curador);
        p.put("motivo", motivo);
        neo4j.query("""
                        MATCH (c:Contribuicao {id: $id})
                        SET c.estado = $estado, c.decididaEm = $quando, c.decididaPor = $curador, c.motivo = $motivo
                        WITH c
                        OPTIONAL MATCH (u:Usuario {login: $curador})
                        FOREACH (_ IN CASE WHEN u IS NULL THEN [] ELSE [1] END | CREATE (c)-[:DECIDIDA_POR]->(u))""")
                .bindAll(p).run();
    }

    public void salvarParecer(String id, String parecer) {
        neo4j.query("MATCH (c:Contribuicao {id: $id}) SET c.parecer = $parecer")
                .bindAll(Map.of("id", id, "parecer", parecer)).run();
    }

    public void limparParecer(String id) {
        neo4j.query("MATCH (c:Contribuicao {id: $id}) REMOVE c.parecer").bind(id).to("id").run();
    }

    private static Contribuicao linha(Map<String, Object> l) {
        return new Contribuicao((String) l.get("id"), Operacao.valueOf((String) l.get("operacao")),
                (String) l.get("alvo"), (String) l.get("dados"), (String) l.get("fonte"),
                Estado.valueOf((String) l.get("estado")), (String) l.get("enviadaPor"),
                instante(l.get("criadaEm")), instante(l.get("decididaEm")), (String) l.get("decididaPor"),
                (String) l.get("motivo"), (String) l.get("parecer"));
    }

    private static Instant instante(Object valor) {
        return valor == null ? null : Instant.parse((String) valor);
    }
}
