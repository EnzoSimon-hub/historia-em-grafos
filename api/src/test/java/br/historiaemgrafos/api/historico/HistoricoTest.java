package br.historiaemgrafos.api.historico;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Toda escrita passa por um ponto só, que exige fonte de quem não é curador e grava o histórico. */
class HistoricoTest extends TesteDeIntegracao {

    @Test
    void confiavelSemFonteE400() throws Exception {
        mvc.perform(post("/api/personagens").with(confiavel("bia"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Ana Bolena\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("fonte"))
            .andExpect(jsonPath("$.erros[0].mensagem").value("é obrigatória"));
    }

    @Test
    void curadorSemFontePode() throws Exception {
        mvc.perform(post("/api/personagens").with(curador())
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Ana Bolena\"}"))
            .andExpect(status().isCreated());
    }

    @Test
    void escritaGeraRegistro() throws Exception {
        mvc.perform(post("/api/personagens").with(confiavel("bia"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Ana Bolena\",\"fonte\":\"Ives, 2004\"}"))
            .andExpect(status().isCreated());

        mvc.perform(get("/api/historico").param("usuario", "bia").with(curador()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value("REG-0001"))
            .andExpect(jsonPath("$[0].operacao").value("CRIAR_PERSONAGEM"))
            .andExpect(jsonPath("$[0].login").value("bia"))
            .andExpect(jsonPath("$[0].antes").isEmpty())
            .andExpect(jsonPath("$[0].depois.nome").value("Ana Bolena"))
            .andExpect(jsonPath("$[0].desfeito").value(false));
    }

    @Test
    void edicaoGuardaAntesEDepois() throws Exception {
        mvc.perform(put("/api/personagens/PER-0001").with(confiavel("bia"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Henrique VII de Inglaterra\",\"fonte\":\"Chrimes, 1972\"}"))
            .andExpect(status().isOk());

        mvc.perform(get("/api/historico").param("usuario", "bia").with(curador()))
            .andExpect(jsonPath("$[0].operacao").value("EDITAR_PERSONAGEM"))
            .andExpect(jsonPath("$[0].alvo").value("PER-0001"))
            .andExpect(jsonPath("$[0].antes.nome").value("Henrique VII"))
            .andExpect(jsonPath("$[0].depois.nome").value("Henrique VII de Inglaterra"));
    }

    @Test
    void exclusaoGuardaRelacoes() throws Exception {
        mvc.perform(delete("/api/personagens/PER-0001").with(confiavel("bia"))).andExpect(status().isNoContent());

        mvc.perform(get("/api/historico").param("usuario", "bia").with(curador()))
            .andExpect(jsonPath("$[0].operacao").value("EXCLUIR_PERSONAGEM"))
            .andExpect(jsonPath("$[0].antes.entidade.nome").value("Henrique VII"))
            .andExpect(jsonPath("$[0].antes.relacoes", not(empty())))
            .andExpect(jsonPath("$[0].depois").isEmpty());
    }

    @Test
    void relacaoTambemEntraNoHistorico() throws Exception {
        mvc.perform(put("/api/relacoes").with(confiavel("bia")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"origem\":\"PER-0002\",\"tipo\":\"LUTOU_CONTRA\",\"destino\":\"PER-0003\",\"fonte\":\"X\"}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/historico").param("usuario", "bia").with(curador()))
            .andExpect(jsonPath("$[0].operacao").value("VINCULAR_RELACAO"))
            .andExpect(jsonPath("$[0].alvo").value("PER-0002|LUTOU_CONTRA|PER-0003"));
    }

    @Test
    void escritaRecusadaNaoGeraRegistro() throws Exception {
        mvc.perform(put("/api/personagens/PER-0099").with(confiavel("bia"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"X Y\",\"fonte\":\"Z\"}"))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/historico").param("usuario", "bia").with(curador()))
            .andExpect(jsonPath("$", hasSize(0)));
    }
}
