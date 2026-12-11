package br.historiaemgrafos.api.auditoria;

import br.historiaemgrafos.api.configuracao.ModeloDaAuditoria;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** O Haiku 5.5 recusa o parâmetro de fallback do servidor: mandá-lo derrubaria toda auditoria. */
class ModeloDaAuditoriaTest {

    @Test
    void soHaikuNaoAceitaFallback() {
        assertThat(ModeloDaAuditoria.HAIKU_5_5.aceitaFallback()).isFalse();
        assertThat(ModeloDaAuditoria.SONNET_5_5.aceitaFallback()).isTrue();
        assertThat(ModeloDaAuditoria.OPUS_5_5.aceitaFallback()).isTrue();
    }

    @Test
    void porIdSoAceitaOsDaLista() {
        assertThat(ModeloDaAuditoria.porId("claude-opus-5-5")).contains(ModeloDaAuditoria.OPUS_5_5);
        assertThat(ModeloDaAuditoria.porId("x")).isEmpty();
    }
}
