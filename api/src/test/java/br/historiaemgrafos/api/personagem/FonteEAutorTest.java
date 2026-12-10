package br.historiaemgrafos.api.personagem;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Toda informação nova guarda de onde veio (fonte) e quem a colocou (autor). */
class FonteEAutorTest extends TesteDeIntegracao {

    private static final String IVES = "Ives, The Life and Death of Anne Boleyn, 2004";

    @Test
    void criarGuardaFonteEAutor() throws Exception {
        String id = com.jayway.jsonpath.JsonPath.read(mvc.perform(post("/api/personagens").with(curador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Ana Bolena\",\"fonte\":\"" + IVES + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fonte").value(IVES))
                .andExpect(jsonPath("$.autor").value("curador"))
                .andReturn().getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/personagens/" + id))
            .andExpect(jsonPath("$.fonte").value(IVES))
            .andExpect(jsonPath("$.autor").value("curador"));
    }

    @Test
    void editarTrocaFonteEAutor() throws Exception {
        mvc.perform(put("/api/personagens/PER-0001").with(confiavel("bia"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Henrique VII\",\"dinastia\":\"Tudor\",\"fonte\":\"Chrimes, Henry VII, 1972\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fonte").value("Chrimes, Henry VII, 1972"))
            .andExpect(jsonPath("$.autor").value("bia"));
    }

    @Test
    void eventoELocalTambem() throws Exception {
        mvc.perform(post("/api/eventos").with(curador()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Coroação de Ana Bolena\",\"fonte\":\"" + IVES + "\"}"))
            .andExpect(jsonPath("$.fonte").value(IVES)).andExpect(jsonPath("$.autor").value("curador"));
        mvc.perform(post("/api/locais").with(curador()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Abadia de Westminster\",\"fonte\":\"" + IVES + "\"}"))
            .andExpect(jsonPath("$.fonte").value(IVES)).andExpect(jsonPath("$.autor").value("curador"));
    }

    @Test
    void relacaoMostraFonteNoGrafo() throws Exception {
        mvc.perform(put("/api/relacoes").with(curador()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"origem\":\"PER-0002\",\"tipo\":\"LUTOU_CONTRA\",\"destino\":\"PER-0003\",\"fonte\":\"" + IVES + "\"}"))
            .andExpect(jsonPath("$.fonte").value(IVES))
            .andExpect(jsonPath("$.autor").value("curador"));

        mvc.perform(get("/api/relacoes").param("entidade", "PER-0003"))
            .andExpect(jsonPath("$[?(@.tipo == 'LUTOU_CONTRA')].fonte").value(hasItem(IVES)))
            .andExpect(jsonPath("$[?(@.tipo == 'LUTOU_CONTRA')].autor").value(hasItem("curador")));
        mvc.perform(get("/api/grafo"))
            .andExpect(jsonPath("$.arestas[?(@.tipo == 'LUTOU_CONTRA')].fonte").value(hasItem(IVES)))
            .andExpect(jsonPath("$.arestas[?(@.tipo == 'LUTOU_CONTRA')].autor").value(hasItem("curador")));
    }

    @Test
    void participacaoGuardaFonte() throws Exception {
        mvc.perform(put("/api/personagens/PER-0001/eventos/EVE-0002").with(curador())
                .contentType(MediaType.APPLICATION_JSON).content("{\"fonte\":\"" + IVES + "\"}"));
        mvc.perform(get("/api/personagens/PER-0001/eventos/EVE-0002"))
            .andExpect(jsonPath("$.fonte").value(IVES))
            .andExpect(jsonPath("$.autor").value("curador"));
    }

    @Test
    void acervoDeExemploSemFonte() throws Exception {
        mvc.perform(get("/api/personagens/PER-0001"))
            .andExpect(jsonPath("$.fonte").isEmpty())
            .andExpect(jsonPath("$.autor").isEmpty());
    }
}
