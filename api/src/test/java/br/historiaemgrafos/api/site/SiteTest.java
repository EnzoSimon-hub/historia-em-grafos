package br.historiaemgrafos.api.site;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Hospedada, a API entrega também o site (o React compilado), no mesmo endereço. */
@TestPropertySource(properties = "site.arquivos=classpath:/site-de-teste/")
class SiteTest extends TesteDeIntegracao {

    private static final String PAGINA = "site de teste";

    @Test
    void enderecosDasTelasEntregamAPagina() throws Exception {
        /* Abrir o link ou dar F5 em qualquer tela: quem decide o que mostrar é o React. */
        for (String tela : new String[]{"/grafo", "/personagens/PER-0001", "/painel?aba=fila", "/index.html"}) {
            mvc.perform(get(tela)).andExpect(status().isOk()).andExpect(content().string(containsString(PAGINA)));
        }
    }

    @Test
    void aRaizTambemEntregaAPagina() throws Exception {
        /* O MockMvc não segue o encaminhamento; que /index.html entrega a página está no teste acima. */
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void aPaginaNaoFicaVelhaNoNavegador() throws Exception {
        mvc.perform(get("/grafo")).andExpect(header().string("Cache-Control", containsString("no-cache")));
    }

    @Test
    void arquivoDoSiteSaiComoEle() throws Exception {
        mvc.perform(get("/assets/app.js")).andExpect(status().isOk())
                .andExpect(content().string(containsString("console.log")));
    }

    @Test
    void arquivoQueNaoExisteE404() throws Exception {
        mvc.perform(get("/assets/sumiu.js")).andExpect(status().isNotFound());
    }

    @Test
    void rotaDaApiQueNaoExisteContinua404EmJson() throws Exception {
        for (String rota : new String[]{"/api", "/api/nao-existe"}) {
            mvc.perform(get(rota)).andExpect(status().isNotFound())
                    .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        }
    }
}
