package br.historiaemgrafos.api.local;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** CRUD do recurso locais, contra o Neo4j real com o acervo de exemplo (3 locais). */
class LocalTest extends TesteDeIntegracao {

    private ResultActions postar(String json) throws Exception {
        return mvc.perform(post("/api/locais").with(curador()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions alterar(String id, String json) throws Exception {
        return mvc.perform(put("/api/locais/" + id).with(curador()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void listaOsTresLocaisPorNome() throws Exception {
        mvc.perform(get("/api/locais"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(3)))
            .andExpect(jsonPath("$[0].nome").value("Escócia"))
            .andExpect(jsonPath("$[1].nome").value("Inglaterra"))
            .andExpect(jsonPath("$[2].nome").value("York"));
    }

    @Test
    void filtraPorNome() throws Exception {
        mvc.perform(get("/api/locais").param("nome", "york"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value("LOC-0002"));
    }

    @Test
    void buscaPorId() throws Exception {
        mvc.perform(get("/api/locais/LOC-0001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Inglaterra"))
            .andExpect(jsonPath("$.tipo").value("Reino"))
            .andExpect(jsonPath("$.descricao").doesNotExist());
    }

    @Test
    void localInexistente404() throws Exception {
        mvc.perform(get("/api/locais/LOC-9999"))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Não existe local com id LOC-9999."));
    }

    @Test
    void criaComProximoId() throws Exception {
        postar("{\"nome\":\"  Londres \",\"tipo\":\"Cidade\",\"descricao\":\"Capital do reino.\"}")
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "/api/locais/LOC-0004"))
            .andExpect(jsonPath("$.id").value("LOC-0004"))
            .andExpect(jsonPath("$.nome").value("Londres"))
            .andExpect(jsonPath("$.tipo").value("Cidade"));
        mvc.perform(get("/api/locais/LOC-0004")).andExpect(jsonPath("$.descricao").value("Capital do reino."));
    }

    @Test
    void criarSemTokenE401() throws Exception {
        mvc.perform(post("/api/locais").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Londres\"}"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/locais")).andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void validaCampos() throws Exception {
        postar("{\"nome\":\" \",\"tipo\":\"" + "x".repeat(41) + "\",\"descricao\":\"" + "x".repeat(501) + "\"}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros", hasSize(3)))
            .andExpect(jsonPath("$.erros[0].campo").value("nome"))
            .andExpect(jsonPath("$.erros[0].mensagem").value("é obrigatório"))
            .andExpect(jsonPath("$.erros[1].campo").value("tipo"))
            .andExpect(jsonPath("$.erros[2].campo").value("descricao"));
    }

    @Test
    void alteraEPreservaId() throws Exception {
        alterar("LOC-0003", "{\"nome\":\"Reino da Escócia\",\"tipo\":\"Reino\",\"descricao\":\"Ao norte da Inglaterra.\"}")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("LOC-0003"))
            .andExpect(jsonPath("$.nome").value("Reino da Escócia"));
        alterar("LOC-9999", "{\"nome\":\"Lugar nenhum\"}").andExpect(status().isNotFound());
    }

    @Test
    void excluiE204DepoisGet404() throws Exception {
        mvc.perform(delete("/api/locais/LOC-0003").with(curador())).andExpect(status().isNoContent());
        mvc.perform(get("/api/locais/LOC-0003")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/locais/LOC-0003").with(curador())).andExpect(status().isNotFound());
    }

    /** Excluir um local desfaz as relações dele (GOVERNOU, CONTEM, HOUVE_A) — e o grafo deixa de mostrá-las. */
    @Test
    void excluirLocalApagaSuasRelacoes() throws Exception {
        mvc.perform(delete("/api/locais/LOC-0001").with(curador())).andExpect(status().isNoContent());

        mvc.perform(get("/api/grafo"))
            .andExpect(jsonPath("$.nos", hasSize(12)))
            .andExpect(jsonPath("$.arestas", hasSize(13)))
            .andExpect(jsonPath("$.arestas[?(@.origem == 'LOC-0001' || @.destino == 'LOC-0001')]", hasSize(0)));
        mvc.perform(get("/api/relacoes").param("entidade", "PER-0001"))
            .andExpect(jsonPath("$[?(@.tipo == 'GOVERNOU')]", hasSize(0)));
    }
}
