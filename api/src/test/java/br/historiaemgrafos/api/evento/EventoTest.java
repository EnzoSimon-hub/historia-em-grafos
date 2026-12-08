package br.historiaemgrafos.api.evento;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** CRUD do recurso eventos, contra o Neo4j real com o acervo de exemplo (4 eventos). */
class EventoTest extends TesteDeIntegracao {

    private ResultActions postar(String json) throws Exception {
        return mvc.perform(post("/api/eventos").with(curador()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions alterar(String id, String json) throws Exception {
        return mvc.perform(put("/api/eventos/" + id).with(curador()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void listaOsQuatroEventosDoAcervoPorNome() throws Exception {
        mvc.perform(get("/api/eventos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)))
            .andExpect(jsonPath("$[0].nome").value("Batalha de Bosworth"))
            .andExpect(jsonPath("$[1].nome").value("Derrota da Armada Espanhola"));
    }

    @Test
    void filtraPorNome() throws Exception {
        mvc.perform(get("/api/eventos").param("nome", "armada"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value("EVE-0004"));
    }

    @Test
    void buscaPorId() throws Exception {
        mvc.perform(get("/api/eventos/EVE-0001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Batalha de Bosworth"))
            .andExpect(jsonPath("$.data").value("1485-08-22"));
    }

    @Test
    void eventoInexistenteResponde404() throws Exception {
        mvc.perform(get("/api/eventos/EVE-9999"))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
            .andExpect(jsonPath("$.detail").value("Não existe evento com id EVE-9999."));
    }

    @Test
    void criaEventoComProximoId() throws Exception {
        postar("""
                {"nome":"Guerra das Rosas","data":"1455-1487","descricao":"Disputa entre Lancaster e York"}""")
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", endsWith("/api/eventos/EVE-0005")))
            .andExpect(jsonPath("$.id").value("EVE-0005"))
            .andExpect(jsonPath("$.descricao").value("Disputa entre Lancaster e York"));

        mvc.perform(get("/api/eventos/EVE-0005"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value("1455-1487"));
    }

    /* A data é texto livre ("c. 1204"); um ano mandado como número é aceito como texto. */
    @Test
    void dataNumericaViraTexto() throws Exception {
        postar("""
                {"nome":"Ato de Supremacia","data":1534}""")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data").value("1534"));
    }

    @Test
    void recusaEventoInvalido() throws Exception {
        postar("{\"nome\":\" \",\"data\":\"" + "x".repeat(41) + "\",\"descricao\":\"" + "y".repeat(501) + "\"}")
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Dados inválidos"))
            .andExpect(jsonPath("$.erros", hasSize(3)))
            .andExpect(jsonPath("$.erros[0].campo").value("nome"))
            .andExpect(jsonPath("$.erros[0].mensagem").value("é obrigatório"))
            .andExpect(jsonPath("$.erros[1].campo").value("data"))
            .andExpect(jsonPath("$.erros[1].mensagem").value("deve ter no máximo 40 caracteres"))
            .andExpect(jsonPath("$.erros[2].campo").value("descricao"))
            .andExpect(jsonPath("$.erros[2].mensagem").value("deve ter no máximo 500 caracteres"));
    }

    @Test
    void atualizaEvento() throws Exception {
        alterar("EVE-0002", """
                {"nome":"Reforma Anglicana","data":"1534"}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("EVE-0002"))
            .andExpect(jsonPath("$.nome").value("Reforma Anglicana"));

        mvc.perform(get("/api/eventos/EVE-0002"))
            .andExpect(jsonPath("$.nome").value("Reforma Anglicana"));

        alterar("EVE-9999", """
                {"nome":"Qualquer"}""")
            .andExpect(status().isNotFound());
    }

    @Test
    void removeEvento() throws Exception {
        mvc.perform(delete("/api/eventos/EVE-0004").with(curador())).andExpect(status().isNoContent());
        mvc.perform(get("/api/eventos/EVE-0004")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/eventos/EVE-0004").with(curador())).andExpect(status().isNotFound());
    }
}
