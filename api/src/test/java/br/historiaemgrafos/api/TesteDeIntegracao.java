package br.historiaemgrafos.api;

import br.historiaemgrafos.api.carga.CargaInicial;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import br.historiaemgrafos.api.seguranca.ServicoDeTokens;
import br.historiaemgrafos.api.usuario.CadastroEntrada;
import br.historiaemgrafos.api.usuario.GarantirCurador;
import br.historiaemgrafos.api.usuario.Papel;
import br.historiaemgrafos.api.usuario.UsuarioRepository;
import br.historiaemgrafos.api.usuario.UsuarioService;
import org.testcontainers.neo4j.Neo4jContainer;

/**
 * Base dos testes de integração: sobe a aplicação inteira contra um Neo4j real,
 * criado pelo Testcontainers num contêiner Docker descartável.
 *
 * O contêiner é iniciado uma única vez para toda a suíte (e removido pelo
 * Testcontainers ao final). Com @Container, ele pararia ao fim da primeira classe
 * de teste, enquanto o Spring reaproveitaria o contexto apontando para a porta antiga.
 */
/* Credencial e chave próprias dos testes: não dependem do api/config/local.properties da máquina. */
@SpringBootTest(properties = {
        "curador.usuario=curador",
        "curador.senha=senha-de-teste",
        "token.chave=" + TesteDeIntegracao.CHAVE_DE_TESTE,
        "auditoria.ativa=false"
})
@AutoConfigureMockMvc
public abstract class TesteDeIntegracao {

    @ServiceConnection
    static final Neo4jContainer NEO4J = new Neo4jContainer("neo4j:5");

    static {
        NEO4J.start();
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected Neo4jClient neo4j;

    @Autowired
    protected CargaInicial cargaInicial;

    @Autowired
    protected ServicoDeTokens tokens;

    @Autowired
    protected GarantirCurador garantirCurador;

    @Autowired
    protected UsuarioService usuarios;

    @Autowired
    protected UsuarioRepository repositorioDeUsuarios;

    /** Requisição de um novato (cria a conta se ainda não existir). */
    protected RequestPostProcessor novato(String login) {
        return comPapel(login, Papel.NOVATO);
    }

    /** Requisição de alguém confiável (cria a conta se ainda não existir). */
    protected RequestPostProcessor confiavel(String login) {
        return comPapel(login, Papel.CONFIAVEL);
    }

    protected RequestPostProcessor comPapel(String login, Papel papel) {
        if (repositorioDeUsuarios.buscar(login).isEmpty()) {
            usuarios.cadastrar(new CadastroEntrada(login, "Pessoa " + login, "segredo123"));
        }
        repositorioDeUsuarios.mudarPapel(login, papel);
        return autorizacao("Bearer " + tokens.emitir(login).token());
    }

    /** Chave de assinatura dos testes (a mesma passada em token.chave acima). */
    protected static final String CHAVE_DE_TESTE = "chave-de-teste-com-mais-de-32-caracteres";

    /** Requisição feita pelo curador logado: Authorization: Bearer com um token válido. */
    protected RequestPostProcessor curador() {
        return autorizacao("Bearer " + tokens.emitir("curador").token());
    }

    /** Põe qualquer valor no cabeçalho Authorization (para testar valores errados). */
    protected static RequestPostProcessor autorizacao(String valor) {
        return requisicao -> {
            requisicao.addHeader("Authorization", valor);
            return requisicao;
        };
    }

    /** Cada teste começa com o acervo de exemplo intacto: apaga tudo (nós e arestas) e recarrega. */
    @BeforeEach
    protected void restaurarAcervo() {
        neo4j.query("MATCH (n) DETACH DELETE n").run();
        cargaInicial.carregarSeVazio();
        garantirCurador.executar();
    }
}
