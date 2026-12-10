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

    /**
     * Grava um personagem novo com CREATE. O save() do Spring Data faria um upsert
     * (sobrescreveria um id já existente); aqui um id repetido viola a restrição única.
     */
    @Query("""
            CREATE (p:Personagem {id: $id, nome: $nome, dinastia: $dinastia,
                                  nascimento: $nascimento, morte: $morte, regiao: $regiao,
                                  fonte: $fonte, autor: $autor})
            RETURN p""")
    Personagem inserir(String id, String nome, String dinastia, Integer nascimento, Integer morte, String regiao,
                       String fonte, String autor);

    /** Sem fonte nem autor (acervo de exemplo). */
    default Personagem inserir(String id, String nome, String dinastia, Integer nascimento, Integer morte, String regiao) {
        return inserir(id, nome, dinastia, nascimento, morte, regiao, null, null);
    }
}
