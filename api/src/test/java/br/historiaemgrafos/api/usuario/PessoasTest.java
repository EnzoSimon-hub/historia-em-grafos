package br.historiaemgrafos.api.usuario;

import br.historiaemgrafos.api.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** O curador vê as pessoas com o histórico delas e decide em quem confiar. */
class PessoasTest extends TesteDeIntegracao {

    private static final String ANA_BOLENA =
            "{\"operacao\":\"CRIAR_PERSONAGEM\",\"dados\":{\"nome\":\"Ana Bolena\",\"fonte\":\"Ives 2004\"}}";

    private String propor() throws Exception {
        return JsonPath.read(mvc.perform(post("/api/contribuicoes").with(novato("ana"))
                .contentType(MediaType.APPLICATION_JSON).content(ANA_BOLENA))
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions mudarPapel(String login, String papel) throws Exception {
        return mvc.perform(put("/api/usuarios/" + login + "/papel").with(curador())
                .contentType(MediaType.APPLICATION_JSON).content("{\"papel\":\"" + papel + "\"}"));
    }

    @Test
    void pessoasComContagens() throws Exception {
        mvc.perform(post("/api/contribuicoes/" + propor() + "/aprovar").with(curador()));
        mvc.perform(post("/api/contribuicoes/" + propor() + "/recusar").with(curador())
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"repetida\"}"));
        propor();

        mvc.perform(get("/api/usuarios").with(curador()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.login == 'ana')].aprovadas").value(1))
            .andExpect(jsonPath("$[?(@.login == 'ana')].recusadas").value(1))
            .andExpect(jsonPath("$[?(@.login == 'ana')].pendentes").value(1))
            .andExpect(jsonPath("$[?(@.login == 'ana')].papel").value("NOVATO"));
    }

    @Test
    void promoverERebaixar() throws Exception {
        novato("ana");
        String token = tokens.emitir("ana").token();
        mudarPapel("ana", "CONFIAVEL").andExpect(status().isOk()).andExpect(jsonPath("$.papel").value("CONFIAVEL"));
        mvc.perform(post("/api/personagens").with(autorizacao("Bearer " + token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Ana Bolena\",\"fonte\":\"Ives\"}"))
            .andExpect(status().isCreated());
        mudarPapel("ana", "NOVATO").andExpect(status().isOk());
        mvc.perform(post("/api/personagens").with(autorizacao("Bearer " + token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Jane Seymour\",\"fonte\":\"Ives\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void naoMexeNoCurador() throws Exception {
        mudarPapel("curador", "NOVATO")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("O papel do curador não muda por aqui."));
        novato("ana");
        mudarPapel("ana", "CURADOR").andExpect(status().isConflict());
    }

    @Test
    void pessoaInexistenteE404() throws Exception {
        mudarPapel("ninguem", "CONFIAVEL").andExpect(status().isNotFound());
    }
}
