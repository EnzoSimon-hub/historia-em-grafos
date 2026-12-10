package br.historiaemgrafos.api.evento;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;

import java.util.List;

public interface EventoRepository extends Neo4jRepository<Evento, String> {

    List<Evento> findAllByOrderByNomeAsc();

    @Query("MATCH (e:Evento) WHERE toLower(e.nome) CONTAINS toLower($nome) RETURN e ORDER BY e.nome")
    List<Evento> buscarPorNome(String nome);

    /** Maior número já usado em um id EVE-NNNN, ou null com nenhum evento. */
    @Query("MATCH (e:Evento) RETURN max(toInteger(substring(e.id, 4)))")
    Integer maiorNumero();

    /** Grava com CREATE: um id repetido viola a restrição única em vez de sobrescrever. */
    @Query("CREATE (e:Evento {id: $id, nome: $nome, data: $data, descricao: $descricao, fonte: $fonte, autor: $autor}) RETURN e")
    Evento inserir(String id, String nome, String data, String descricao, String fonte, String autor);

    /** Sem fonte nem autor (acervo de exemplo). */
    default Evento inserir(String id, String nome, String data, String descricao) {
        return inserir(id, nome, data, descricao, null, null);
    }
}
