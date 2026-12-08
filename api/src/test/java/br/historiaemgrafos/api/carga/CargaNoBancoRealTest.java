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

        assertThat(cargaInicial.carregarSeVazio()).isEqualTo(new CargaInicial.Resultado(0, 0, 0, 0, 0));
        mvc.perform(get("/api/eventos")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void personagensExcluidosNaoVoltamAoReiniciar() throws Exception {
        neo4j.query("MATCH (p:Personagem) DETACH DELETE p").run();

        assertThat(cargaInicial.carregarSeVazio()).isEqualTo(new CargaInicial.Resultado(0, 0, 0, 0, 0));
        mvc.perform(get("/api/personagens")).andExpect(jsonPath("$", hasSize(0)));
    }

    /**
     * Banco criado na Etapa 07: personagens, eventos e participações já carregados (e marcados),
     * sem locais nem as relações gerais. A próxima subida acrescenta só o que falta.
     */
    @Test
    void bancoDaEtapa07RecebeLocaisERelacoes() throws Exception {
        neo4j.query("MATCH (l:Local) DETACH DELETE l").run();
        neo4j.query("MATCH ()-[r]->() WHERE type(r) <> 'PARTICIPOU_DA' DELETE r").run();
        neo4j.query("MATCH (c:CargaInicial) WHERE c.acervo IN ['locais', 'relacoes'] DELETE c").run();

        assertThat(cargaInicial.carregarSeVazio()).isEqualTo(new CargaInicial.Resultado(0, 0, 0, 3, 13));
        assertThat(neo4j.query("MATCH ()-[r:PARTICIPOU_DA]->() RETURN count(r)").fetchAs(Long.class).one())
                .contains(6L);
        mvc.perform(get("/api/relacoes")).andExpect(jsonPath("$", hasSize(19)));

        assertThat(cargaInicial.carregarSeVazio()).isEqualTo(new CargaInicial.Resultado(0, 0, 0, 0, 0));
        mvc.perform(get("/api/relacoes")).andExpect(jsonPath("$", hasSize(19)));
    }
}
