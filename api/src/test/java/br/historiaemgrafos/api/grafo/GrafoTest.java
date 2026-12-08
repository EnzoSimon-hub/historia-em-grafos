package br.historiaemgrafos.api.grafo;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** GET /api/grafo: o acervo inteiro como nós e arestas (proposta, operação O10). */
class GrafoTest extends TesteDeIntegracao {

    @Test
    void devolveTrezeNosEDezenoveArestas() throws Exception {
        mvc.perform(get("/api/grafo"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nos", hasSize(13)))
            .andExpect(jsonPath("$.arestas", hasSize(19)))
            .andExpect(jsonPath("$.nos[0].entidade").value("Personagem"))
            .andExpect(jsonPath("$.nos[12].entidade").value("Local"));
    }

    @Test
    void noDePersonagemTemAtributos() throws Exception {
        mvc.perform(get("/api/grafo"))
            .andExpect(jsonPath("$.nos[?(@.id == 'PER-0001')].entidade", hasItem("Personagem")))
            .andExpect(jsonPath("$.nos[?(@.id == 'PER-0001')].nome", hasItem("Henrique VII")))
            .andExpect(jsonPath("$.nos[?(@.id == 'PER-0001')].atributos.dinastia", hasItem("Casa Tudor")))
            .andExpect(jsonPath("$.nos[?(@.id == 'EVE-0001')].atributos.data", hasItem("1485-08-22")));
    }

    @Test
    void noDeLocalTemTipo() throws Exception {
        mvc.perform(get("/api/grafo"))
            .andExpect(jsonPath("$.nos[?(@.id == 'LOC-0001')].entidade", hasItem("Local")))
            .andExpect(jsonPath("$.nos[?(@.id == 'LOC-0001')].atributos.tipo", hasItem("Reino")));
    }

    @Test
    void arestaTemTipoDoCatalogo() throws Exception {
        mvc.perform(get("/api/grafo"))
            .andExpect(jsonPath("$.arestas[?(@.origem == 'LOC-0001' && @.destino == 'LOC-0002')].tipo", hasItem("CONTEM")))
            .andExpect(jsonPath("$.arestas[?(@.origem == 'PER-0001' && @.destino == 'PER-0002')].tipo", hasItem("PAI_DE")))
            .andExpect(jsonPath("$.arestas[?(@.origem == 'PER-0006' && @.destino == 'LOC-0003')].tipo", hasItem("GOVERNOU")));
    }

    @Test
    void grafoEPublico() throws Exception {
        mvc.perform(get("/api/grafo").with(autorizacao("Basic abc"))).andExpect(status().isOk());
    }
}
