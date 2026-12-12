package br.historiaemgrafos.api.apresentacao;

import br.historiaemgrafos.api.TesteDeIntegracao;
import br.historiaemgrafos.api.contribuicao.ContribuicaoRepository;
import br.historiaemgrafos.api.contribuicao.Estado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** O botão escondido que volta o acervo ao ponto de começar a apresentação. */
class ReinicioTest extends TesteDeIntegracao {

    private static final String ROTA = "/api/apresentacao/reiniciar";
    private static final String CONTRADITO =
            "{\"veredito\":\"CONTRADITO\",\"explicacao\":\"O pai é Henrique VII.\",\"evidencias\":[],"
            + "\"entidades\":{},\"quando\":\"2026-12-12T12:00:00Z\",\"modelo\":\"claude-sonnet-5-5\"}";

    @Autowired
    private ContribuicaoRepository contribuicoes;

    @Autowired
    private JsonMapper json;

    private String castelo;
    private String falsa;

    @BeforeEach
    void prepararOCaso() throws Exception {
        castelo = json.readTree(mvc.perform(post("/api/locais").with(curador()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Fotheringhay Castle\",\"tipo\":\"Castelo\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).path("id").asString();
        falsa = propor(novato("teste1"), "PER-0005", "PAI_DE", "PER-0002");
        contribuicoes.salvarParecer(falsa, CONTRADITO);
    }

    private String propor(RequestPostProcessor quem, String origem, String tipo, String destino) throws Exception {
        return json.readTree(mvc.perform(post("/api/contribuicoes").with(quem).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"operacao":"VINCULAR_RELACAO","dados":{"origem":"%s","tipo":"%s","destino":"%s",
                                 "fonte":"Ross, C. Richard III (1981)"}}""".formatted(origem, tipo, destino)))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString())
                .path("id").asString();
    }

    private void decidir(String id, String decisao) throws Exception {
        mvc.perform(post("/api/contribuicoes/" + id + "/" + decisao).with(curador())
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"errado\"}")).andExpect(status().isOk());
    }

    private long contar(String consulta) {
        return neo4j.query(consulta).fetchAs(Long.class).one().orElse(0L);
    }

    private long nascimentosNoCastelo() {
        return contar("MATCH (:Personagem {nome: 'Ricardo III'})-[r {tipo: 'NASCEU_EM'}]->"
                + "(:Local {nome: 'Fotheringhay Castle'}) RETURN count(r)");
    }

    @Test
    void depoisDoEnsaioOCasteloVoltaAFaltarEAFilaFicaSoComAFalsa() throws Exception {
        long relacoesAntes = contar("MATCH ()-[r]->() WHERE r.tipo IS NOT NULL RETURN count(r)");
        String verdadeira = propor(novato("novata"), "PER-0004", "NASCEU_EM", castelo);
        decidir(verdadeira, "aprovar");
        assertThat(nascimentosNoCastelo()).isEqualTo(1);

        mvc.perform(post(ROTA).with(curador())).andExpect(status().isOk())
                .andExpect(jsonPath("$.parecerDaFalsa").value("CONTRADITO"));

        assertThat(nascimentosNoCastelo()).isZero();
        assertThat(contribuicoes.buscar(verdadeira)).isEmpty();
        assertThat(contribuicoes.listar(null, Estado.PENDENTE)).extracting("id").containsExactly(falsa);
        /* O resto do acervo fica como estava. */
        assertThat(contar("MATCH ()-[r]->() WHERE r.tipo IS NOT NULL RETURN count(r)")).isEqualTo(relacoesAntes);
    }

    @Test
    void falsaRecusadaVoltaParaAFilaComOParecerGuardado() throws Exception {
        decidir(falsa, "recusar");
        mvc.perform(post(ROTA).with(curador())).andExpect(status().isOk());
        var c = contribuicoes.buscar(falsa).orElseThrow();
        assertThat(c.estado()).isEqualTo(Estado.PENDENTE);
        assertThat(c.decididaPor()).isNull();
        assertThat(c.motivo()).isNull();
        assertThat(c.parecer()).contains("CONTRADITO");
        assertThat(contar("MATCH (:Contribuicao)-[d:DECIDIDA_POR]->() RETURN count(d)")).isZero();
        /* E dá para decidir de novo, como na primeira vez. */
        decidir(falsa, "recusar");
    }

    @Test
    void falsaAprovadaSemQuererSaiDoAcervo() throws Exception {
        decidir(falsa, "aprovar");
        mvc.perform(post(ROTA).with(curador())).andExpect(status().isOk());
        assertThat(contar("MATCH (:Personagem {id: 'PER-0005'})-[r {tipo: 'PAI_DE'}]->(:Personagem {id: 'PER-0002'}) "
                + "RETURN count(r)")).isZero();
        assertThat(contribuicoes.buscar(falsa).orElseThrow().estado()).isEqualTo(Estado.PENDENTE);
    }

    @Test
    void naoMexeNasContribuicoesNemNasContasDosOutros() throws Exception {
        String outra = propor(novato("teste2"), "PER-0004", "MORREU_EM", "LOC-0001");
        mvc.perform(post(ROTA).with(curador())).andExpect(status().isOk());
        assertThat(contribuicoes.buscar(outra)).isPresent();
        assertThat(repositorioDeUsuarios.buscar("teste2")).isPresent();
    }

    @Test
    void deixaSonnetComAuditoriaAutomaticaDesligada() throws Exception {
        mvc.perform(post(ROTA).with(curador())).andExpect(status().isOk());
        mvc.perform(get("/api/configuracoes").with(curador()))
                .andExpect(jsonPath("$.modelo").value("claude-sonnet-5-5"))
                .andExpect(jsonPath("$.auditoriaAutomatica").value(false))
                .andExpect(jsonPath("$.limiteDiario").value(100));
    }

    @Test
    void podeSerUsadoDuasVezesSeguidas() throws Exception {
        mvc.perform(post(ROTA).with(curador())).andExpect(status().isOk());
        mvc.perform(post(ROTA).with(curador())).andExpect(status().isOk());
        assertThat(contribuicoes.listar(null, Estado.PENDENTE)).extracting("id").containsExactly(falsa);
    }

    @Test
    void semAPropostaFalsaAvisaENaoMudaNada() throws Exception {
        String verdadeira = propor(novato("novata"), "PER-0004", "NASCEU_EM", castelo);
        decidir(verdadeira, "aprovar");
        neo4j.query("MATCH (c:Contribuicao {id: '" + falsa + "'}) DETACH DELETE c").run();
        mvc.perform(post(ROTA).with(curador())).andExpect(status().isConflict());
        assertThat(nascimentosNoCastelo()).isEqualTo(1);
    }

    @Test
    void soOCuradorReinicia() throws Exception {
        mvc.perform(post(ROTA)).andExpect(status().isUnauthorized());
        mvc.perform(post(ROTA).with(novato("novata"))).andExpect(status().isForbidden());
        mvc.perform(post(ROTA).with(confiavel("confia"))).andExpect(status().isForbidden());
    }
}
