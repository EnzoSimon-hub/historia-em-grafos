package br.historiaemgrafos.api.seguranca;

import br.historiaemgrafos.api.TesteDeIntegracao;
import br.historiaemgrafos.api.usuario.Papel;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** O papel decide o que cada conta pode fazer; ele é lido do banco a cada requisição. */
class ProtecaoPorPapelTest extends TesteDeIntegracao {

    private static MockHttpServletRequestBuilder novoPersonagem() {
        return post("/api/personagens").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Ana Bolena\",\"fonte\":\"Ives, 2004\"}");
    }

    @Test
    void novatoNaoEscreveDireto() throws Exception {
        mvc.perform(novoPersonagem().with(novato("ana")))
            .andExpect(status().isForbidden())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Sem permissão"))
            .andExpect(jsonPath("$.detail").value("Novatos enviam mudanças como contribuição, para revisão."));
    }

    @Test
    void confiavelEscreveDireto() throws Exception {
        mvc.perform(novoPersonagem().with(confiavel("bia"))).andExpect(status().isCreated());
    }

    @Test
    void rebaixarValeNaHora() throws Exception {
        RequestPostProcessor bia = confiavel("bia");
        mvc.perform(novoPersonagem().with(bia)).andExpect(status().isCreated());
        neo4j.query("MATCH (u:Usuario {login: 'bia'}) SET u.papel = 'NOVATO'").run();
        mvc.perform(novoPersonagem().with(bia)).andExpect(status().isForbidden());
    }

    @Test
    void usuarioApagadoE401() throws Exception {
        RequestPostProcessor ana = novato("ana");
        neo4j.query("MATCH (u:Usuario {login: $login}) DELETE u").bindAll(Map.of("login", "ana")).run();
        mvc.perform(novoPersonagem().with(ana))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value("Sessão inválida. Entre de novo."));
    }

    @Test
    void rotasDoCurador() throws Exception {
        mvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios").with(novato("ana")))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.detail").value("Só o curador pode fazer isso."));
        mvc.perform(get("/api/usuarios").with(comPapel("bia", Papel.CONFIAVEL))).andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios").with(curador())).andExpect(status().isOk());
    }
}
