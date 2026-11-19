package br.historiaemgrafos.api.personagem;

import br.historiaemgrafos.api.TesteDeIntegracao;
import br.historiaemgrafos.api.carga.CargaInicial;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ConsultaPersonagemTest extends TesteDeIntegracao {

    @Autowired
    PersonagemRepository repository;

    @Autowired
    CargaInicial cargaInicial;

    @BeforeEach
    void restauraAcervo() {
        repository.deleteAll();
        cargaInicial.carregarSeVazio();
    }

    @Test
    void listaTodosOsSeisDaCargaInicialOrdenadosPorNome() throws Exception {
        mvc.perform(get("/api/personagens"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith("application/json"))
            .andExpect(jsonPath("$", hasSize(6)))
            .andExpect(jsonPath("$[0].nome").value("Eduardo IV"))
            .andExpect(jsonPath("$[5].nome").value("Ricardo III"));
    }

    @Test
    void filtraPorNomeSemDiferenciarMaiusculas() throws Exception {
        mvc.perform(get("/api/personagens").param("nome", "HENRIQUE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].nome", everyItem(containsString("Henrique"))));
    }

    @Test
    void filtroSemResultadoDevolveListaVazia() throws Exception {
        mvc.perform(get("/api/personagens").param("nome", "napoleao"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void buscaPorIdDevolveOPersonagem() throws Exception {
        mvc.perform(get("/api/personagens/PER-0002"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("PER-0002"))
            .andExpect(jsonPath("$.nome").value("Henrique VIII"))
            .andExpect(jsonPath("$.dinastia").value("Casa Tudor"))
            .andExpect(jsonPath("$.nascimento").value(1491))
            .andExpect(jsonPath("$.morte").value(1547));
    }

    @Test
    void idInexistenteDevolve404Padronizado() throws Exception {
        mvc.perform(get("/api/personagens/PER-9999"))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
            .andExpect(jsonPath("$.detail").value("Não existe personagem com id PER-9999."))
            .andExpect(jsonPath("$.instance").value("/api/personagens/PER-9999"));
    }

    @Test
    void rotaInexistenteDevolve404Padronizado() throws Exception {
        mvc.perform(get("/api/inexistente"))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.title").value("Rota não encontrada"))
            .andExpect(jsonPath("$.detail").value("Não existe a rota /api/inexistente."));
    }

    @Test
    void cargaInicialNaoDuplicaComBancoPreenchido() throws Exception {
        assertThat(cargaInicial.carregarSeVazio()).isZero();

        mvc.perform(get("/api/personagens"))
            .andExpect(jsonPath("$", hasSize(6)));
    }
}
