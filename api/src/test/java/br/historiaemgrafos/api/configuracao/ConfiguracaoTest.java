package br.historiaemgrafos.api.configuracao;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Aba Configurações: os ajustes da IA auditora, guardados no banco e só do curador. */
class ConfiguracaoTest extends TesteDeIntegracao {

    private static final String OPUS_30 = """
            {"auditoriaAutomatica": true, "modelo": "claude-opus-5-5", "limiteDiario": 30}""";

    @Test
    void semNadaSalvoDevolveOsValoresIniciais() throws Exception {
        mvc.perform(get("/api/configuracoes").with(curador()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.auditoriaAutomatica").value(false))
            .andExpect(jsonPath("$.modelo").value("claude-haiku-5-5"))
            .andExpect(jsonPath("$.limiteDiario").value(100))
            .andExpect(jsonPath("$.usadasHoje").value(0))
            .andExpect(jsonPath("$.alteradoPor").value(nullValue()))
            .andExpect(jsonPath("$.modelos[*].id").value(contains("claude-haiku-5-5", "claude-sonnet-5-5", "claude-opus-5-5")))
            .andExpect(jsonPath("$.modelos[0].custoEstimadoUsd").value(0.0007));
    }

    @Test
    void curadorSalvaEOValorPersiste() throws Exception {
        mvc.perform(put("/api/configuracoes").with(curador()).contentType(MediaType.APPLICATION_JSON).content(OPUS_30))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.auditoriaAutomatica").value(true))
            .andExpect(jsonPath("$.modelo").value("claude-opus-5-5"))
            .andExpect(jsonPath("$.limiteDiario").value(30))
            .andExpect(jsonPath("$.alteradoPor").value("curador"));

        mvc.perform(get("/api/configuracoes").with(curador()))
            .andExpect(jsonPath("$.auditoriaAutomatica").value(true))
            .andExpect(jsonPath("$.modelo").value("claude-opus-5-5"))
            .andExpect(jsonPath("$.limiteDiario").value(30))
            .andExpect(jsonPath("$.alteradoPor").value("curador"))
            .andExpect(jsonPath("$.alteradoEm").exists());
    }

    @Test
    void validaCampos() throws Exception {
        mvc.perform(put("/api/configuracoes").with(curador()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"auditoriaAutomatica": null, "modelo": "gpt-4", "limiteDiario": 0}"""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erros[0].campo").value("auditoriaAutomatica"))
            .andExpect(jsonPath("$.erros[0].mensagem").value("é obrigatório"))
            .andExpect(jsonPath("$.erros[1].campo").value("modelo"))
            .andExpect(jsonPath("$.erros[1].mensagem").value("não está na lista de modelos"))
            .andExpect(jsonPath("$.erros[2].campo").value("limiteDiario"))
            .andExpect(jsonPath("$.erros[2].mensagem").value("deve estar entre 1 e 10000"));

        mvc.perform(put("/api/configuracoes").with(curador()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"auditoriaAutomatica": true, "modelo": "claude-haiku-5-5", "limiteDiario": 10001}"""))
            .andExpect(status().isBadRequest());
    }

    @Test
    void soOCuradorLeOuMuda() throws Exception {
        mvc.perform(get("/api/configuracoes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/configuracoes").with(novato("ana"))).andExpect(status().isForbidden());
        mvc.perform(put("/api/configuracoes").with(novato("ana")).contentType(MediaType.APPLICATION_JSON).content(OPUS_30))
            .andExpect(status().isForbidden());
        mvc.perform(put("/api/configuracoes").with(confiavel("bia")).contentType(MediaType.APPLICATION_JSON).content(OPUS_30))
            .andExpect(status().isForbidden());
    }
}
