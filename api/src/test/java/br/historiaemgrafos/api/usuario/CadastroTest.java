package br.historiaemgrafos.api.usuario;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** POST /api/usuarios: qualquer pessoa cria conta e entra como novato. */
class CadastroTest extends TesteDeIntegracao {

    private static final String ANA = "{\"login\":\"Ana\",\"nome\":\"Ana Lima\",\"senha\":\"segredo123\"}";

    private ResultActions cadastrar(String json) throws Exception {
        return mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void cadastroCriaNovato() throws Exception {
        cadastrar(ANA)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.login").value("ana"))
            .andExpect(jsonPath("$.nome").value("Ana Lima"))
            .andExpect(jsonPath("$.papel").value("NOVATO"))
            .andExpect(jsonPath("$.senha").doesNotExist())
            .andExpect(jsonPath("$.hashSenha").doesNotExist());
    }

    @Test
    void loginRepetidoE409() throws Exception {
        cadastrar(ANA).andExpect(status().isCreated());
        cadastrar("{\"login\":\"ANA\",\"nome\":\"Outra Ana\",\"senha\":\"segredo456\"}")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Esse login já existe. Escolha outro."))
            .andExpect(jsonPath("$.erros[0].campo").value("login"));
    }

    @Test
    void camposInvalidos() throws Exception {
        cadastrar("{\"login\":\"a b\",\"nome\":\"A\",\"senha\":\"curta\"}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("login"))
            .andExpect(jsonPath("$.erros[1].campo").value("nome"))
            .andExpect(jsonPath("$.erros[2].campo").value("senha"));
    }

    @Test
    void novatoEntra() throws Exception {
        cadastrar(ANA).andExpect(status().isCreated());
        mvc.perform(post("/api/sessao").contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuario\":\"ANA\",\"senha\":\"segredo123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.usuario").value("ana"))
            .andExpect(jsonPath("$.papel").value("NOVATO"))
            .andExpect(jsonPath("$.nome").value("Ana Lima"));
    }
}
