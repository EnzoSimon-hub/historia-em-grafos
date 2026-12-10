package br.historiaemgrafos.api.local;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;

import java.util.List;

public interface LocalRepository extends Neo4jRepository<Local, String> {

    List<Local> findAllByOrderByNomeAsc();

    @Query("MATCH (l:Local) WHERE toLower(l.nome) CONTAINS toLower($nome) RETURN l ORDER BY l.nome")
    List<Local> buscarPorNome(String nome);

    /** Maior número já usado em um id LOC-NNNN, ou null com nenhum local. */
    @Query("MATCH (l:Local) RETURN max(toInteger(substring(l.id, 4)))")
    Integer maiorNumero();

    /** Grava com CREATE: um id repetido viola a restrição única em vez de sobrescrever. */
    @Query("CREATE (l:Local {id: $id, nome: $nome, tipo: $tipo, descricao: $descricao, fonte: $fonte, autor: $autor}) RETURN l")
    Local inserir(String id, String nome, String tipo, String descricao, String fonte, String autor);

    /** Sem fonte nem autor (acervo de exemplo). */
    default Local inserir(String id, String nome, String tipo, String descricao) {
        return inserir(id, nome, tipo, descricao, null, null);
    }
}
