package br.historiaemgrafos.api.carga;

import br.historiaemgrafos.api.TesteDeIntegracao;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * O acervo de exemplo entra uma única vez. O que o curador apagar pela API continua
 * apagado depois de reiniciar a aplicação (a carga não "ressuscita" dados excluídos).
 */
class CargaNoBancoRealTest extends TesteDeIntegracao {

    @Test
    void eventosExcluidosNaoVoltamAoReiniciar() throws Exception {
        neo4j.query("MATCH (e:Evento) DETACH DELETE e").run();

        assertThat(cargaInicial.carregarSeVazio()).isEqualTo(new CargaInicial.Resultado(0, 0, 0));
        mvc.perform(get("/api/eventos")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void personagensExcluidosNaoVoltamAoReiniciar() throws Exception {
        neo4j.query("MATCH (p:Personagem) DETACH DELETE p").run();

        assertThat(cargaInicial.carregarSeVazio()).isEqualTo(new CargaInicial.Resultado(0, 0, 0));
        mvc.perform(get("/api/personagens")).andExpect(jsonPath("$", hasSize(0)));
    }
}
