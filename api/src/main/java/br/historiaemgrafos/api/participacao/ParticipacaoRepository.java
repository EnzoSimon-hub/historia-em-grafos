package br.historiaemgrafos.api.participacao;

import br.historiaemgrafos.api.evento.Evento;
import br.historiaemgrafos.api.personagem.Personagem;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Acesso à aresta (:Personagem)-[:PARTICIPOU_DA {descricao}]->(:Evento).
 *
 * A relação não é mapeada com @Relationship nas entidades: assim um save() de Personagem
 * ou de Evento nunca apaga participações, e as respostas não têm ciclos. Todo o Cypher
 * da relação fica aqui; o resto da API não conhece o banco.
 */
@Repository
public class ParticipacaoRepository {

    private final Neo4jClient neo4j;

    public ParticipacaoRepository(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    /** Eventos de que o personagem participou, por nome do evento. */
    public List<Vinculo<Evento>> eventosDe(String personagemId) {
        return neo4j.query("""
                        MATCH (:Personagem {id: $personagem})-[r:PARTICIPOU_DA]->(e:Evento)
                        RETURN e.id AS id, e.nome AS nome, e.data AS data, e.descricao AS descricao,
                               r.descricao AS vinculo, r.fonte AS fonte, r.autor AS autor
                        ORDER BY e.nome""")
                .bindAll(parametros(personagemId, null, null))
                .fetch().all().stream()
                .map(l -> new Vinculo<>(new Evento(texto(l, "id"), texto(l, "nome"), texto(l, "data"),
                        texto(l, "descricao")), texto(l, "vinculo"), texto(l, "fonte"), texto(l, "autor")))
                .toList();
    }

    /** Personagens que participaram do evento, por nome do personagem. */
    public List<Vinculo<Personagem>> participantesDe(String eventoId) {
        return neo4j.query("""
                        MATCH (p:Personagem)-[r:PARTICIPOU_DA]->(:Evento {id: $evento})
                        RETURN p.id AS id, p.nome AS nome, p.dinastia AS dinastia, p.nascimento AS nascimento,
                               p.morte AS morte, p.regiao AS regiao, r.descricao AS vinculo, r.fonte AS fonte, r.autor AS autor
                        ORDER BY p.nome""")
                .bindAll(parametros(null, eventoId, null))
                .fetch().all().stream()
                .map(l -> new Vinculo<>(new Personagem(texto(l, "id"), texto(l, "nome"), texto(l, "dinastia"),
                        inteiro(l, "nascimento"), inteiro(l, "morte"), texto(l, "regiao")), texto(l, "vinculo"),
                        texto(l, "fonte"), texto(l, "autor")))
                .toList();
    }

    /** Uma participação específica, com o evento e a descrição; vazio se o vínculo não existe. */
    public Optional<Vinculo<Evento>> participacao(String personagemId, String eventoId) {
        return neo4j.query("""
                        MATCH (:Personagem {id: $personagem})-[r:PARTICIPOU_DA]->(e:Evento {id: $evento})
                        RETURN e.id AS id, e.nome AS nome, e.data AS data, e.descricao AS descricao,
                               r.descricao AS vinculo, r.fonte AS fonte, r.autor AS autor""")
                .bindAll(parametros(personagemId, eventoId, null))
                .fetch().one()
                .map(l -> new Vinculo<>(new Evento(texto(l, "id"), texto(l, "nome"), texto(l, "data"),
                        texto(l, "descricao")), texto(l, "vinculo"), texto(l, "fonte"), texto(l, "autor")));
    }

    public boolean existe(String personagemId, String eventoId) {
        return neo4j.query("""
                        MATCH (:Personagem {id: $personagem})-[r:PARTICIPOU_DA]->(:Evento {id: $evento})
                        RETURN count(r) > 0""")
                .bindAll(parametros(personagemId, eventoId, null))
                .fetchAs(Boolean.class).one().orElse(false);
    }

    /**
     * Cria a aresta ou, se já existir, só troca a descrição (MERGE: nunca duplica).
     * Devolve false se o personagem ou o evento não existir.
     */
    public boolean vincular(String personagemId, String eventoId, String descricao) {
        return vincular(personagemId, eventoId, descricao, null, null);
    }

    /** Como o de cima, gravando também a fonte e o autor na aresta. */
    public boolean vincular(String personagemId, String eventoId, String descricao, String fonte, String autor) {
        Map<String, Object> parametros = parametros(personagemId, eventoId, descricao);
        parametros.put("fonte", fonte);
        parametros.put("autor", autor);
        return neo4j.query("""
                        MATCH (p:Personagem {id: $personagem})
                        MATCH (e:Evento {id: $evento})
                        MERGE (p)-[r:PARTICIPOU_DA]->(e)
                        SET r.descricao = $descricao, r.fonte = $fonte, r.autor = $autor
                        RETURN count(r)""")
                .bindAll(parametros)
                .fetchAs(Long.class).one().orElse(0L) > 0;
    }

    /** Apaga a aresta, se existir. Devolve se havia o que apagar. */
    public boolean desvincular(String personagemId, String eventoId) {
        return neo4j.query("""
                        MATCH (:Personagem {id: $personagem})-[r:PARTICIPOU_DA]->(:Evento {id: $evento})
                        DELETE r
                        RETURN count(*)""")
                .bindAll(parametros(personagemId, eventoId, null))
                .fetchAs(Long.class).one().orElse(0L) > 0;
    }

    /** HashMap porque Map.of não aceita null (descrição ausente). */
    private static Map<String, Object> parametros(String personagemId, String eventoId, String descricao) {
        Map<String, Object> p = new HashMap<>();
        p.put("personagem", personagemId);
        p.put("evento", eventoId);
        p.put("descricao", descricao);
        return p;
    }

    private static String texto(Map<String, Object> linha, String coluna) {
        return (String) linha.get(coluna);
    }

    private static Integer inteiro(Map<String, Object> linha, String coluna) {
        return linha.get(coluna) instanceof Number n ? n.intValue() : null;
    }
}
