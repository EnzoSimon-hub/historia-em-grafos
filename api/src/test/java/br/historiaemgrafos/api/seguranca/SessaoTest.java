package br.historiaemgrafos.api.seguranca;

import br.historiaemgrafos.api.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** POST /api/sessao: o login do curador. */
class SessaoTest extends TesteDeIntegracao {

    private ResultActions entrar(String json) throws Exception {
        return mvc.perform(post("/api/sessao").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void entraComCredencialCerta() throws Exception {
        String resposta = entrar("{\"usuario\":\"curador\",\"senha\":\"senha-de-teste\"}")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.usuario").value("curador"))
            .andExpect(jsonPath("$.papel").value("CURADOR"))
            .andExpect(jsonPath("$.token").value(not(emptyString())))
            .andExpect(jsonPath("$.expiraEm").exists())
            .andReturn().getResponse().getContentAsString();

        String token = JsonPath.read(resposta, "$.token");
        mvc.perform(post("/api/eventos").with(autorizacao("Bearer " + token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Coroação de Henrique VII\"}"))
            .andExpect(status().isCreated());
    }

    @Test
    void recusaSenhaErrada() throws Exception {
        recusado(entrar("{\"usuario\":\"curador\",\"senha\":\"errada\"}"));
    }

    @Test
    void recusaUsuarioErrado() throws Exception {
        recusado(entrar("{\"usuario\":\"visitante\",\"senha\":\"senha-de-teste\"}"));
    }

    private static void recusado(ResultActions resposta) throws Exception {
        resposta
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(header().string("WWW-Authenticate", "Bearer"))
            .andExpect(jsonPath("$.title").value("Não autenticado"))
            .andExpect(jsonPath("$.detail").value("Usuário ou senha incorretos."));
    }

    @Test
    void camposEmBrancoSao400() throws Exception {
        entrar("{\"usuario\":\"  \",\"senha\":\"\"}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("usuario"))
            .andExpect(jsonPath("$.erros[1].campo").value("senha"));
    }
}
