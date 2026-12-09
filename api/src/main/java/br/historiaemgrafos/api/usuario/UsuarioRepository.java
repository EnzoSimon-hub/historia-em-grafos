package br.historiaemgrafos.api.usuario;

import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Acesso aos nós :Usuario. Quem chama já passa o login em minúsculas. */
@Repository
public class UsuarioRepository {

    private static final String COLUNAS =
            " RETURN u.login AS login, u.nome AS nome, u.hashSenha AS hashSenha, u.papel AS papel, u.criadoEm AS criadoEm";

    private final Neo4jClient neo4j;

    public UsuarioRepository(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    public Optional<Usuario> buscar(String login) {
        return neo4j.query("MATCH (u:Usuario {login: $login})" + COLUNAS)
                .bindAll(Map.of("login", login))
                .fetch().one().map(UsuarioRepository::linha);
    }

    public List<Usuario> todos() {
        return neo4j.query("MATCH (u:Usuario)" + COLUNAS + " ORDER BY u.login")
                .fetch().all().stream().map(UsuarioRepository::linha).toList();
    }

    /** Cria o usuário. Login repetido viola a restrição única do banco. */
    public Usuario inserir(Usuario u) {
        neo4j.query("CREATE (u:Usuario {login: $login, nome: $nome, hashSenha: $hashSenha, papel: $papel, criadoEm: $criadoEm})")
                .bindAll(parametros(u)).run();
        return u;
    }

    /** Cria ou substitui (usado só para a conta do curador, que vem da configuração). */
    public void salvar(Usuario u) {
        neo4j.query("MERGE (u:Usuario {login: $login}) SET u.nome = $nome, u.hashSenha = $hashSenha, "
                        + "u.papel = $papel, u.criadoEm = coalesce(u.criadoEm, $criadoEm)")
                .bindAll(parametros(u)).run();
    }

    public void mudarPapel(String login, Papel papel) {
        neo4j.query("MATCH (u:Usuario {login: $login}) SET u.papel = $papel")
                .bindAll(Map.of("login", login, "papel", papel.name())).run();
    }

    private static Map<String, Object> parametros(Usuario u) {
        return Map.of("login", u.login(), "nome", u.nome(), "hashSenha", u.hashSenha(),
                "papel", u.papel().name(), "criadoEm", u.criadoEm().toString());
    }

    private static Usuario linha(Map<String, Object> l) {
        return new Usuario((String) l.get("login"), (String) l.get("nome"), (String) l.get("hashSenha"),
                Papel.valueOf((String) l.get("papel")), Instant.parse((String) l.get("criadoEm")));
    }
}
