package br.historiaemgrafos.api.auditoria;

import br.historiaemgrafos.api.TesteDeIntegracao;
import br.historiaemgrafos.api.configuracao.ConfiguracaoEntrada;
import br.historiaemgrafos.api.configuracao.ConfiguracaoService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** O limite diário de auditorias automáticas vale para o sistema inteiro, não importa quantas contas existam. */
@Import(LimiteDiarioTest.Falsos.class)
class LimiteDiarioTest extends TesteDeIntegracao {

    /** Relógio que o teste adianta à mão (começa na hora real, para os tokens valerem). */
    static class RelogioFalso extends Clock {
        volatile Instant instante = Instant.now();

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return this; }
        @Override public Instant instant() { return instante; }
    }

    @TestConfiguration
    static class Falsos {
        @Bean @Primary AuditorTest.WikidataFalso wikidataFalso() { return new AuditorTest.WikidataFalso(); }
        @Bean @Primary AuditorTest.JuizFalso juizFalso() { return new AuditorTest.JuizFalso(); }
        @Bean @Primary RelogioFalso relogioFalso() { return new RelogioFalso(); }
    }

    @Autowired AuditorTest.JuizFalso juiz;
    @Autowired RelogioFalso relogio;
    @Autowired ConfiguracaoService configuracoes;

    @BeforeEach
    void zerar() {
        juiz.recebidos.clear();
        juiz.falha = null;
        relogio.instante = Instant.now();
    }

    private void configurar(boolean automatica, String modelo, int limite) {
        configuracoes.salvar(new ConfiguracaoEntrada(automatica, modelo, limite), "curador");
    }

    private String proporRelacao(String descricao) throws Exception {
        String corpo = "{\"operacao\":\"VINCULAR_RELACAO\",\"dados\":{\"origem\":\"PER-0001\",\"tipo\":\"PAI_DE\","
                + "\"destino\":\"PER-0002\",\"descricao\":\"" + descricao + "\",\"fonte\":\"Chrimes 1972\"}}";
        return JsonPath.read(mvc.perform(post("/api/contribuicoes").with(novato("ana"))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    /** Espera o parecer aparecer (a auditoria roda em segundo plano) e devolve veredito e explicação. */
    private List<String> parecer(String id) throws Exception {
        for (int i = 0; i < 50; i++) {
            String corpo = mvc.perform(get("/api/contribuicoes/" + id).with(curador()))
                    .andReturn().getResponse().getContentAsString();
            if (JsonPath.read(corpo, "$.parecer") != null) {
                return List.of(JsonPath.read(corpo, "$.parecer.veredito"), JsonPath.read(corpo, "$.parecer.explicacao"));
            }
            Thread.sleep(100);
        }
        throw new AssertionError("a contribuição " + id + " ficou sem parecer");
    }

    @Test
    void ligadaAuditaAteOLimiteEDepoisMarcaLimite() throws Exception {
        configurar(true, "claude-haiku-5-5", 2);
        String a = proporRelacao("a");
        String b = proporRelacao("b");
        String c = proporRelacao("c");

        assertThat(parecer(a).get(0)).isEqualTo("CONFIRMADO");
        assertThat(parecer(b).get(0)).isEqualTo("CONFIRMADO");
        assertThat(parecer(c)).containsExactly("INDISPONIVEL", Auditor.LIMITE_ATINGIDO.formatted(2));
        assertThat(juiz.recebidos).hasSize(2);
        mvc.perform(get("/api/configuracoes").with(curador())).andExpect(jsonPath("$.usadasHoje").value(2));
    }

    @Test
    void auditarDeNovoIgnoraOLimiteEADesligada() throws Exception {
        configurar(false, "claude-haiku-5-5", 1);
        String id = proporRelacao("a");
        assertThat(parecer(id).get(1)).isEqualTo(Auditor.DESLIGADA);

        mvc.perform(post("/api/contribuicoes/" + id + "/auditar").with(curador())).andExpect(status().isAccepted());
        assertThat(parecer(id).get(0)).isEqualTo("CONFIRMADO");
        assertThat(configuracoes.usadasHoje()).isZero();
    }

    @Test
    void viraODiaNoFusoDeSaoPaulo() throws Exception {
        configurar(true, "claude-haiku-5-5", 1);
        relogio.instante = Instant.parse("2026-12-11T02:30:00Z");   /* ainda dia 10 em São Paulo */
        assertThat(parecer(proporRelacao("a")).get(0)).isEqualTo("CONFIRMADO");

        relogio.instante = Instant.parse("2026-12-11T02:59:00Z");
        assertThat(parecer(proporRelacao("b")).get(1)).isEqualTo(Auditor.LIMITE_ATINGIDO.formatted(1));

        relogio.instante = Instant.parse("2026-12-11T03:00:00Z");   /* meia-noite em São Paulo: dia 11 */
        assertThat(parecer(proporRelacao("c")).get(0)).isEqualTo("CONFIRMADO");
    }

    @Test
    void baixarOLimiteAbaixoDoUsadoBloqueiaSemErro() throws Exception {
        configurar(true, "claude-haiku-5-5", 5);
        for (String d : List.of("a", "b", "c")) assertThat(parecer(proporRelacao(d)).get(0)).isEqualTo("CONFIRMADO");

        mvc.perform(put("/api/configuracoes").with(curador()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"auditoriaAutomatica": true, "modelo": "claude-haiku-5-5", "limiteDiario": 1}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.usadasHoje").value(3));
        assertThat(parecer(proporRelacao("d")).get(1)).isEqualTo(Auditor.LIMITE_ATINGIDO.formatted(1));
    }

    @Test
    void reservaConcorrenteNaoPassaDoLimite() throws Exception {
        configurar(true, "claude-haiku-5-5", 5);
        ExecutorService threads = Executors.newFixedThreadPool(20);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Boolean>> reservas = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            reservas.add(threads.submit(() -> {
                largada.await();
                return configuracoes.reservarAuditoria();
            }));
        }
        largada.countDown();
        int aceitas = 0;
        for (Future<Boolean> r : reservas) if (r.get()) aceitas++;
        threads.shutdown();

        assertThat(aceitas).isEqualTo(5);
        assertThat(configuracoes.usadasHoje()).isEqualTo(5);
    }

    /* Sem restrição de unicidade, dois MERGE simultâneos num banco novo podiam criar dois nós,
       e daí em diante toda leitura (.one()) falharia. */
    @Test
    void soPodeExistirUmNoDeConfiguracao() {
        configuracoes.ler();
        assertThatThrownBy(() -> neo4j.query("CREATE (:Configuracao {id: 'geral'})").run())
                .isInstanceOf(RuntimeException.class);
    }

    /* A decisão roda na requisição da proposta: se ler a configuração falhar, a proposta já foi
       gravada. Ela tem que responder 201 e nascer com parecer "indisponível", não 500 e "Auditando…". */
    @Test
    void falhaAoLerAConfiguracaoNaoDerrubaAProposta() throws Exception {
        configurar(true, "claude-haiku-5-5", 5);
        neo4j.query("MATCH (c:Configuracao) SET c.limiteDiario = 'quebrado'").run();
        String id = proporRelacao("a");
        assertThat(parecer(id)).containsExactly("INDISPONIVEL", Auditor.FALHA_GERAL);
        assertThat(juiz.recebidos).isEmpty();
    }
}
