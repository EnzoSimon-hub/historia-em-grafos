package br.historiaemgrafos.api.personagem;

import br.historiaemgrafos.api.TesteDeIntegracao;
import br.historiaemgrafos.api.carga.CargaInicial;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AlteracaoExclusaoPersonagemTest extends TesteDeIntegracao {

    @Autowired
    PersonagemRepository repository;

    @Autowired
    CargaInicial cargaInicial;

    @BeforeEach
    void restauraAcervo() {
        repository.deleteAll();
        cargaInicial.carregarSeVazio();
    }

    private ResultActions alterar(String id, String json) throws Exception {
        return mvc.perform(put("/api/personagens/" + id).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void atualizaPersonagem() throws Exception {
        alterar("PER-0005", """
                {"nome":"Eduardo IV","dinastia":"Casa York","nascimento":1442,"morte":1483,"regiao":"Inglaterra"}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("PER-0005"))
            .andExpect(jsonPath("$.dinastia").value("Casa York"))
            .andExpect(jsonPath("$.regiao").value("Inglaterra"));

        mvc.perform(get("/api/personagens/PER-0005"))
            .andExpect(jsonPath("$.dinastia").value("Casa York"));
    }

    @Test
    void putSubstituiTudoEIgnoraIdDoCorpo() throws Exception {
        alterar("PER-0005", """
                {"id":"PER-0001","nome":"Eduardo IV"}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("PER-0005"))
            .andExpect(jsonPath("$.dinastia").value(nullValue()))
            .andExpect(jsonPath("$.nascimento").value(nullValue()));

        mvc.perform(get("/api/personagens/PER-0001"))
            .andExpect(jsonPath("$.nome").value("Henrique VII"));
        mvc.perform(get("/api/personagens")).andExpect(jsonPath("$", hasSize(6)));
    }

    @Test
    void putEmIdInexistenteDevolve404() throws Exception {
        alterar("PER-9999", """
                {"nome":"Ninguém"}""")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Recurso não encontrado"));

        mvc.perform(get("/api/personagens")).andExpect(jsonPath("$", hasSize(6)));
    }

    @Test
    void putInvalidoDevolve400ComErros() throws Exception {
        alterar("PER-0005", """
                {"nome":""}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Dados inválidos"))
            .andExpect(jsonPath("$.erros[0].campo").value("nome"));

        mvc.perform(get("/api/personagens/PER-0005"))
            .andExpect(jsonPath("$.nome").value("Eduardo IV"));
    }

    @Test
    void removePersonagem() throws Exception {
        mvc.perform(delete("/api/personagens/PER-0004"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        mvc.perform(get("/api/personagens/PER-0004")).andExpect(status().isNotFound());
        mvc.perform(get("/api/personagens")).andExpect(jsonPath("$", hasSize(5)));
    }

    @Test
    void removerInexistenteDevolve404() throws Exception {
        mvc.perform(delete("/api/personagens/PER-9999"))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.detail").value("Não existe personagem com id PER-9999."));
    }

    @Test
    void metodoNaoSuportadoDevolve405() throws Exception {
        mvc.perform(delete("/api/personagens"))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.title").value("Método não permitido"))
            .andExpect(jsonPath("$.detail").value("O método DELETE não é aceito em /api/personagens."))
            .andExpect(header().string("Allow", containsString("GET")));
    }
}
