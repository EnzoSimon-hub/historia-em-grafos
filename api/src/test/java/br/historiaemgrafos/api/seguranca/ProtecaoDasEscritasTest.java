package br.historiaemgrafos.api.seguranca;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Leitura é pública; toda escrita exige o token do curador. */
class ProtecaoDasEscritasTest extends TesteDeIntegracao {

    private static final String SEM_TOKEN = "Entre como curador para alterar o acervo.";
    private static final String VENCIDO = "Sua sessão expirou. Entre de novo.";
    private static final String INVALIDO = "Sessão inválida. Entre de novo.";

    /** As quatro formas de escrita que a API tinha antes do login. */
    private static List<MockHttpServletRequestBuilder> escritas() {
        return List.of(
            post("/api/personagens").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Ana Bolena\"}"),
            put("/api/eventos/EVE-0001").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Bosworth\"}"),
            delete("/api/personagens/PER-0001"),
            put("/api/personagens/PER-0001/eventos/EVE-0002").contentType(MediaType.APPLICATION_JSON).content("{}"));
    }

    private void recusada(MockHttpServletRequestBuilder escrita, String detalhe) throws Exception {
        mvc.perform(escrita)
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(header().string("WWW-Authenticate", "Bearer"))
            .andExpect(jsonPath("$.title").value("Não autenticado"))
            .andExpect(jsonPath("$.detail").value(detalhe));
    }

    /** Token assinado com a chave certa, mas emitido 3 horas atrás (valia 2). */
    private static String tokenVencido() {
        return new ServicoDeTokens(new ConfiguracaoDoToken(CHAVE_DE_TESTE, Duration.ofHours(2)),
                Clock.fixed(Instant.now().minus(Duration.ofHours(3)), ZoneOffset.UTC))
                .emitir("curador").token();
    }

    @Test
    void escritaSemTokenE401() throws Exception {
        for (MockHttpServletRequestBuilder escrita : escritas()) {
            recusada(escrita, SEM_TOKEN);
        }
        mvc.perform(get("/api/personagens/PER-0001")).andExpect(status().isOk());
    }

    @Test
    void tokenVencidoE401ComMensagemPropria() throws Exception {
        for (MockHttpServletRequestBuilder escrita : escritas()) {
            recusada(escrita.with(autorizacao("Bearer " + tokenVencido())), VENCIDO);
        }
    }

    @Test
    void cabecalhoEstranhoE401Invalido() throws Exception {
        String deOutraChave = new ServicoDeTokens(
                new ConfiguracaoDoToken("outra-chave-de-teste-com-mais-de-32-caracteres", Duration.ofHours(2)),
                Clock.systemUTC()).emitir("curador").token();
        for (String valor : List.of("Bearer", "Basic abc", "Bearer a b", "Bearer " + deOutraChave)) {
            recusada(post("/api/eventos").with(autorizacao(valor))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Bosworth\"}"), INVALIDO);
        }
    }

    @Test
    void leituraIgnoraTokenRuim() throws Exception {
        for (RequestPostProcessor ruim : List.of(autorizacao("Bearer " + tokenVencido()), autorizacao("Basic abc"))) {
            mvc.perform(get("/api/personagens").with(ruim)).andExpect(status().isOk());
        }
    }

    @Test
    void errosDeEscritaAutenticadaMantemOCodigo() throws Exception {
        mvc.perform(post("/api/personagens").with(curador())
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Corpo da requisição inválido"));
        mvc.perform(post("/api/personagens").with(curador())
                .contentType(MediaType.TEXT_PLAIN).content("Ana Bolena"))
            .andExpect(status().isUnsupportedMediaType());
        mvc.perform(delete("/api/personagens").with(curador()))
            .andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/nada").with(curador()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Rota não encontrada"));
        mvc.perform(get("/api/nada"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Rota não encontrada"));
    }
}
