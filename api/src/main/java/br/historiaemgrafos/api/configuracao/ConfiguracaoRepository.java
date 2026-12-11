package br.historiaemgrafos.api.configuracao;

import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * O nó único :Configuracao {id: 'geral'}. Ele nasce sob demanda (MERGE) com os valores iniciais,
 * então não depende de nada rodar na subida da API.
 */
@Repository
public class ConfiguracaoRepository {

    static final int LIMITE_INICIAL = 100;

    /* Cria o nó com os valores iniciais se ele ainda não existe. Usado por toda consulta. */
    private static final String GARANTIR = """
            MERGE (c:Configuracao {id: 'geral'})
              ON CREATE SET c.auditoriaAutomatica = $ativa, c.modelo = $modelo, c.limiteDiario = $limite
            """;

    private static final String COLUNAS = """
             RETURN c.auditoriaAutomatica AS auditoriaAutomatica, c.modelo AS modelo, c.limiteDiario AS limiteDiario,
                    c.alteradoPor AS alteradoPor, c.alteradoEm AS alteradoEm""";

    private final Neo4jClient neo4j;

    public ConfiguracaoRepository(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    public Configuracao ler(boolean ativaInicial) {
        return neo4j.query(GARANTIR + "WITH c\n" + COLUNAS)
                .bindAll(iniciais(ativaInicial)).fetch().one().map(ConfiguracaoRepository::linha).orElseThrow();
    }

    public Configuracao salvar(boolean ativaInicial, boolean auditoriaAutomatica, String modelo, int limite,
                               String login, Instant quando) {
        Map<String, Object> p = iniciais(ativaInicial);
        p.put("novaAtiva", auditoriaAutomatica);
        p.put("novoModelo", modelo);
        p.put("novoLimite", limite);
        p.put("login", login);
        p.put("quando", quando.toString());
        return neo4j.query(GARANTIR + """
                        SET c.auditoriaAutomatica = $novaAtiva, c.modelo = $novoModelo, c.limiteDiario = $novoLimite,
                            c.alteradoPor = $login, c.alteradoEm = $quando
                        WITH c
                        """ + COLUNAS)
                .bindAll(p).fetch().one().map(ConfiguracaoRepository::linha).orElseThrow();
    }

    /** Auditorias automáticas já reservadas no dia (texto ISO, ex.: 2026-12-11). */
    public int usadas(boolean ativaInicial, String dia) {
        Map<String, Object> p = iniciais(ativaInicial);
        p.put("dia", dia);
        return neo4j.query(GARANTIR + """
                        RETURN CASE WHEN c.auditoriasDia = $dia THEN coalesce(c.auditoriasUsadas, 0) ELSE 0 END""")
                .bindAll(p).fetchAs(Long.class).one().orElse(0L).intValue();
    }

    /**
     * Reserva uma auditoria automática no dia, se ainda houver vaga. É uma consulta só: o SET da
     * trava pega o bloqueio de escrita do nó antes de ler o contador, então duas reservas ao mesmo
     * tempo nunca leem o mesmo valor. Num dia novo o contador recomeça do zero.
     */
    public boolean reservar(boolean ativaInicial, String dia) {
        Map<String, Object> p = iniciais(ativaInicial);
        p.put("dia", dia);
        return neo4j.query(GARANTIR + """
                        SET c.trava = true
                        WITH c, CASE WHEN c.auditoriasDia = $dia THEN coalesce(c.auditoriasUsadas, 0) ELSE 0 END AS usadas
                        WITH c, usadas, usadas < c.limiteDiario AS cabe
                        SET c.auditoriasDia = $dia,
                            c.auditoriasUsadas = CASE WHEN cabe THEN usadas + 1 ELSE usadas END
                        REMOVE c.trava
                        RETURN cabe""")
                .bindAll(p).fetchAs(Boolean.class).one().orElse(false);
    }

    private static Map<String, Object> iniciais(boolean ativa) {
        Map<String, Object> p = new HashMap<>();
        p.put("ativa", ativa);
        p.put("modelo", ModeloDaAuditoria.PADRAO.id());
        p.put("limite", LIMITE_INICIAL);
        return p;
    }

    private static Configuracao linha(Map<String, Object> l) {
        Object quando = l.get("alteradoEm");
        return new Configuracao((Boolean) l.get("auditoriaAutomatica"), (String) l.get("modelo"),
                ((Number) l.get("limiteDiario")).intValue(), (String) l.get("alteradoPor"),
                quando == null ? null : Instant.parse((String) quando));
    }
}
