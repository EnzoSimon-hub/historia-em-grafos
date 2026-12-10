package br.historiaemgrafos.api.relacao;

import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Acesso às arestas de relação do grafo (todas as do catálogo).
 *
 * Como o Cypher não aceita o tipo de aresta nem o rótulo de nó como parâmetro, os nomes
 * (RELACIONADO_A, :Personagem...) entram no texto da consulta — mas só a partir das
 * constantes do {@link Catalogo}, nunca de texto vindo do cliente. Ids, tipo e descrição
 * vão sempre como parâmetros ($origem, $tipo...).
 */
@Repository
public class RelacaoRepository {

    /** Devolve as colunas de uma relação (a)-[r]->(b) no formato que linha() espera. */
    private static final String COLUNAS = """
            RETURN a.id AS origemId, a.nome AS origemNome, %s AS origemEntidade,
                   coalesce(r.tipo, type(r)) AS tipo,
                   b.id AS destinoId, b.nome AS destinoNome, %s AS destinoEntidade,
                   r.descricao AS descricao, r.fonte AS fonte, r.autor AS autor
            """.formatted(especie("a"), especie("b"));

    private static final String ORDEM = " ORDER BY tipo, origemNome, destinoNome";

    private final Neo4jClient neo4j;

    public RelacaoRepository(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    /** A entidade com este id, de qualquer espécie; vazio se não existir. */
    public Optional<Ponta> entidade(String id) {
        return neo4j.query("""
                        MATCH (n) WHERE (n:Personagem OR n:Evento OR n:Local) AND n.id = $id
                        RETURN n.id AS id, n.nome AS nome, %s AS entidade""".formatted(especie("n")))
                .bindAll(Map.of("id", id))
                .fetch().one()
                .map(l -> new Ponta(texto(l, "id"), texto(l, "nome"), texto(l, "entidade")));
    }

    public List<RelacaoResposta> todas() {
        return neo4j.query("MATCH (a)-[r:" + Catalogo.TODAS_AS_ARESTAS + "]->(b) " + COLUNAS + ORDEM)
                .fetch().all().stream().map(RelacaoRepository::linha).toList();
    }

    /** Relações em que a entidade aparece como origem ou como destino. */
    public List<RelacaoResposta> daEntidade(String id) {
        return neo4j.query("MATCH (a)-[r:" + Catalogo.TODAS_AS_ARESTAS + "]->(b) WHERE a.id = $id OR b.id = $id "
                        + COLUNAS + ORDEM)
                .bindAll(Map.of("id", id))
                .fetch().all().stream().map(RelacaoRepository::linha).toList();
    }

    public Optional<RelacaoResposta> buscar(String origem, RegraDoCatalogo regra, String destino) {
        return neo4j.query(padrao(regra) + " " + COLUNAS)
                .bindAll(parametros(origem, regra, destino, null))
                .fetch().one().map(RelacaoRepository::linha);
    }

    /**
     * Cria a relação ou, se o trio já existir, só troca a descrição (MERGE: nunca duplica).
     * Devolve true se criou. As duas entidades precisam existir (o serviço confere antes).
     */
    public boolean vincular(String origem, RegraDoCatalogo regra, String destino, String descricao) {
        return vincular(origem, regra, destino, descricao, null, null);
    }

    /** Como o de cima, gravando também a fonte e o autor na aresta. */
    public boolean vincular(String origem, RegraDoCatalogo regra, String destino, String descricao,
                            String fonte, String autor) {
        boolean existia = buscar(origem, regra, destino).isPresent();
        neo4j.query("""
                        MATCH (a:%s {id: $origem})
                        MATCH (b:%s {id: $destino})
                        MERGE (a)-[r:%s]->(b)
                        SET r.descricao = $descricao, r.fonte = $fonte, r.autor = $autor"""
                        .formatted(regra.origem(), regra.destino(), aresta(regra)))
                .bindAll(comAutoria(parametros(origem, regra, destino, descricao), fonte, autor))
                .run();
        return !existia;
    }

    /** Apaga a relação, se existir. Devolve se havia o que apagar. */
    public boolean desvincular(String origem, RegraDoCatalogo regra, String destino) {
        return neo4j.query(padrao(regra) + " DELETE r RETURN count(*)")
                .bindAll(parametros(origem, regra, destino, null))
                .fetchAs(Long.class).one().orElse(0L) > 0;
    }

    /** MATCH da relação exata: rótulos das pontas e aresta vêm da regra do catálogo. */
    private static String padrao(RegraDoCatalogo regra) {
        return "MATCH (a:%s {id: $origem})-[r:%s]->(b:%s {id: $destino})"
                .formatted(regra.origem(), aresta(regra), regra.destino());
    }

    /** "RELACIONADO_A {tipo: $tipo}" para as arestas genéricas; só "CONTEM" para as demais. */
    private static String aresta(RegraDoCatalogo regra) {
        return regra.guardaTipo() ? regra.aresta() + " {tipo: $tipo}" : regra.aresta();
    }

    /** Expressão Cypher que dá a espécie (Personagem, Evento ou Local) de um nó. */
    private static String especie(String no) {
        return "head([rotulo IN labels(" + no + ") WHERE rotulo IN ['Personagem', 'Evento', 'Local']])";
    }

    private static Map<String, Object> comAutoria(Map<String, Object> p, String fonte, String autor) {
        p.put("fonte", fonte);
        p.put("autor", autor);
        return p;
    }

    /** HashMap porque Map.of não aceita null (descrição ausente). */
    private static Map<String, Object> parametros(String origem, RegraDoCatalogo regra, String destino, String descricao) {
        Map<String, Object> p = new HashMap<>();
        p.put("origem", origem);
        p.put("destino", destino);
        p.put("tipo", regra.tipo());
        p.put("descricao", descricao);
        return p;
    }

    private static RelacaoResposta linha(Map<String, Object> l) {
        return new RelacaoResposta(
                new Ponta(texto(l, "origemId"), texto(l, "origemNome"), texto(l, "origemEntidade")),
                texto(l, "tipo"),
                new Ponta(texto(l, "destinoId"), texto(l, "destinoNome"), texto(l, "destinoEntidade")),
                texto(l, "descricao"), texto(l, "fonte"), texto(l, "autor"));
    }

    private static String texto(Map<String, Object> linha, String coluna) {
        Object valor = linha.get(coluna);
        return valor == null ? null : valor.toString();
    }
}
