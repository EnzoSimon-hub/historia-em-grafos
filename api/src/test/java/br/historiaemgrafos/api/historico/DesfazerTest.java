package br.historiaemgrafos.api.historico;

import br.historiaemgrafos.api.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Rebaixar alguém e desfazer tudo o que essa pessoa publicou, sem apagar o que outros mudaram depois. */
class DesfazerTest extends TesteDeIntegracao {

    @Test
    void desfazTudoDeUmaPessoa() throws Exception {
        RequestPostProcessor bia = confiavel("bia");
        mvc.perform(post("/api/personagens").with(bia).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Ana Bolena\",\"fonte\":\"Ives\"}")).andExpect(status().isCreated());
        mvc.perform(put("/api/personagens/PER-0002").with(bia).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Henrique VIII\",\"dinastia\":\"Tudor\",\"nascimento\":1491,\"morte\":1547,"
                        + "\"regiao\":\"Inglaterra\",\"fonte\":\"Scarisbrick\"}")).andExpect(status().isOk());
        mvc.perform(put("/api/relacoes").with(bia).contentType(MediaType.APPLICATION_JSON)
                .content("{\"origem\":\"PER-0005\",\"tipo\":\"PAI_DE\",\"destino\":\"PER-0004\",\"fonte\":\"X\"}"))
            .andExpect(status().isCreated());
        mvc.perform(put("/api/personagens/PER-0002").with(curador()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Henrique VIII\",\"dinastia\":\"Casa de Tudor\",\"nascimento\":1491,"
                        + "\"morte\":1547,\"regiao\":\"Inglaterra\"}")).andExpect(status().isOk());

        mvc.perform(post("/api/usuarios/bia/desfazer").with(curador()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.desfeitos").value(2))
            .andExpect(jsonPath("$.conflitos", hasSize(1)))
            .andExpect(jsonPath("$.conflitos[0].alvo").value("PER-0002"))
            .andExpect(jsonPath("$.conflitos[0].motivo").value("alterado depois por outra pessoa"));

        mvc.perform(get("/api/personagens").param("nome", "Bolena")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/relacoes").param("entidade", "PER-0005"))
            .andExpect(jsonPath("$[?(@.tipo == 'PAI_DE')]", hasSize(0)));
        mvc.perform(get("/api/personagens/PER-0002")).andExpect(jsonPath("$.dinastia").value("Casa de Tudor"));

        /* Repetir não desfaz de novo o que já foi desfeito. */
        mvc.perform(post("/api/usuarios/bia/desfazer").with(curador()))
            .andExpect(jsonPath("$.desfeitos").value(0))
            .andExpect(jsonPath("$.conflitos", hasSize(1)));
    }

    @Test
    void desfazerEdicaoVoltaOsValoresAntigos() throws Exception {
        mvc.perform(put("/api/personagens/PER-0001").with(confiavel("bia")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Henrique Tudor\",\"fonte\":\"X\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/usuarios/bia/desfazer").with(curador())).andExpect(jsonPath("$.desfeitos").value(1));
        mvc.perform(get("/api/personagens/PER-0001"))
            .andExpect(jsonPath("$.nome").value("Henrique VII"))
            .andExpect(jsonPath("$.nascimento").value(1457))
            .andExpect(jsonPath("$.fonte").isEmpty());
    }

    @Test
    void desfazerExclusaoRecriaComRelacoes() throws Exception {
        String antes = mvc.perform(get("/api/relacoes").param("entidade", "PER-0003"))
                .andReturn().getResponse().getContentAsString();
        List<String> tiposAntes = JsonPath.read(antes, "$[*].tipo");

        mvc.perform(delete("/api/personagens/PER-0003").with(confiavel("bia"))).andExpect(status().isNoContent());
        mvc.perform(post("/api/usuarios/bia/desfazer").with(curador())).andExpect(jsonPath("$.desfeitos").value(1));

        mvc.perform(get("/api/personagens/PER-0003")).andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Elizabeth I"));
        String depois = mvc.perform(get("/api/relacoes").param("entidade", "PER-0003"))
                .andReturn().getResponse().getContentAsString();
        List<String> tiposDepois = JsonPath.read(depois, "$[*].tipo");
        assertThat(tiposDepois).containsExactlyInAnyOrderElementsOf(tiposAntes);
    }

    @Test
    void registrosFicamMarcadosComoDesfeitos() throws Exception {
        mvc.perform(post("/api/personagens").with(confiavel("bia")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Ana Bolena\",\"fonte\":\"Ives\"}"));
        mvc.perform(post("/api/usuarios/bia/desfazer").with(curador()));
        mvc.perform(get("/api/historico").param("usuario", "bia").with(curador()))
            .andExpect(jsonPath("$[0].desfeito").value(true));
    }

    @Test
    void desfazerCriacaoNaoApagaRelacaoDeOutraPessoa() throws Exception {
        String criada = mvc.perform(post("/api/personagens").with(confiavel("bia")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Ana Bolena\",\"fonte\":\"Ives\"}")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(criada, "$.id");
        mvc.perform(put("/api/relacoes").with(curador()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"origem\":\"" + id + "\",\"tipo\":\"NASCEU_EM\",\"destino\":\"LOC-0001\"}"))
            .andExpect(status().isCreated());

        mvc.perform(post("/api/usuarios/bia/desfazer").with(curador()))
            .andExpect(jsonPath("$.desfeitos").value(0))
            .andExpect(jsonPath("$.conflitos", hasSize(1)))
            .andExpect(jsonPath("$.conflitos[0].alvo").value(id))
            .andExpect(jsonPath("$.conflitos[0].motivo").value(Desfazedor.RELACOES_DE_OUTROS));
        mvc.perform(get("/api/personagens/" + id)).andExpect(status().isOk());
        mvc.perform(get("/api/relacoes").param("entidade", id)).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void desfazerCriacaoComRelacaoPropriaApagaAsDuas() throws Exception {
        String criada = mvc.perform(post("/api/personagens").with(confiavel("bia")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Ana Bolena\",\"fonte\":\"Ives\"}")).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(criada, "$.id");
        mvc.perform(put("/api/relacoes").with(confiavel("bia")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"origem\":\"" + id + "\",\"tipo\":\"NASCEU_EM\",\"destino\":\"LOC-0001\",\"fonte\":\"Ives\"}"))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/usuarios/bia/desfazer").with(curador()))
            .andExpect(jsonPath("$.desfeitos").value(2))
            .andExpect(jsonPath("$.conflitos", hasSize(0)));
        mvc.perform(get("/api/personagens/" + id)).andExpect(status().isNotFound());
    }
}
