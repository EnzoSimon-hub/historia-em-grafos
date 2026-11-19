package br.historiaemgrafos.api.personagem;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;

import java.util.List;

public interface PersonagemRepository extends Neo4jRepository<Personagem, String> {

    List<Personagem> findAllByOrderByNomeAsc();

    @Query("MATCH (p:Personagem) WHERE toLower(p.nome) CONTAINS toLower($nome) RETURN p ORDER BY p.nome")
    List<Personagem> buscarPorNome(String nome);

    /** Maior número já usado em um id PER-NNNN, ou null com o banco vazio. */
    @Query("MATCH (p:Personagem) RETURN max(toInteger(substring(p.id, 4)))")
    Integer maiorNumero();
}
