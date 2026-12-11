package br.historiaemgrafos.api.configuracao;

import br.historiaemgrafos.api.TesteDeIntegracao;
import br.historiaemgrafos.api.auditoria.Afirmacao;
import br.historiaemgrafos.api.auditoria.EstadoDaCredencial;
import br.historiaemgrafos.api.auditoria.Juiz;
import br.historiaemgrafos.api.auditoria.Julgamento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Aba Configurações: os ajustes da IA auditora, guardados no banco e só do curador. */
@Import(ConfiguracaoTest.Falsos.class)
class ConfiguracaoTest extends TesteDeIntegracao {

    /** IA de mentira: só o teste de credencial importa aqui. */
    static class JuizFalso implements Juiz {
        EstadoDaCredencial estado = EstadoDaCredencial.FUNCIONANDO;
        final List<ModeloDaAuditoria> testados = new ArrayList<>();

        @Override
        public Julgamento julgar(ModeloDaAuditoria modelo, String contribuicao, List<Afirmacao> evidencias) {
            throw new AssertionError("nenhuma auditoria nestes testes");
        }

        @Override
        public EstadoDaCredencial testarCredencial(ModeloDaAuditoria modelo) {
            testados.add(modelo);
            return estado;
        }
    }

    @TestConfiguration
    static class Falsos {
        @Bean @Primary JuizFalso juizFalso() { return new JuizFalso(); }
    }

    @Autowired JuizFalso juiz;

    @BeforeEach
    void zerarJuiz() {
        juiz.estado = EstadoDaCredencial.FUNCIONANDO;
        juiz.testados.clear();
    }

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

    @Test
    void testarCredencialDevolveOEstadoDoJuiz() throws Exception {
        mvc.perform(post("/api/configuracoes/credencial/teste").with(curador()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("FUNCIONANDO"))
            .andExpect(jsonPath("$.mensagem").value("Credencial funcionando: Claude Haiku 5.5 acessível."));
    }

    @Test
    void testarCredencialSemCredencial() throws Exception {
        juiz.estado = EstadoDaCredencial.SEM_CREDENCIAL;
        String corpo = mvc.perform(post("/api/configuracoes/credencial/teste").with(curador()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("SEM_CREDENCIAL"))
            .andReturn().getResponse().getContentAsString();
        assertThat(corpo).doesNotContain("sk-ant");
    }

    @Test
    void testarCredencialUsaOModeloConfigurado() throws Exception {
        mvc.perform(put("/api/configuracoes").with(curador()).contentType(MediaType.APPLICATION_JSON).content(OPUS_30))
            .andExpect(status().isOk());
        mvc.perform(post("/api/configuracoes/credencial/teste").with(curador()))
            .andExpect(jsonPath("$.mensagem").value("Credencial funcionando: Claude Opus 5.5 acessível."));
        assertThat(juiz.testados).containsExactly(ModeloDaAuditoria.OPUS_5_5);
    }

    @Test
    void soOCuradorTesta() throws Exception {
        mvc.perform(post("/api/configuracoes/credencial/teste").with(novato("ana"))).andExpect(status().isForbidden());
        assertThat(juiz.testados).isEmpty();
    }
}
