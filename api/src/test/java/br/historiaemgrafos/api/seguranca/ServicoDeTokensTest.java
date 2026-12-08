package br.historiaemgrafos.api.seguranca;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Emissão e conferência dos tokens, sem Spring: só a classe e um relógio fixo. */
class ServicoDeTokensTest {

    private static final String CHAVE = "chave-de-teste-com-mais-de-32-caracteres";
    private static final Instant AGORA = Instant.parse("2026-12-08T12:00:00Z");

    private static ServicoDeTokens servico(String chave, Instant instante) {
        return new ServicoDeTokens(new ConfiguracaoDoToken(chave, Duration.ofHours(2)),
                Clock.fixed(instante, ZoneOffset.UTC));
    }

    private final ServicoDeTokens tokens = servico(CHAVE, AGORA);

    @Test
    void emiteTokenQueDevolveOUsuario() {
        assertThat(tokens.usuarioDo(tokens.emitir("curador").token())).isEqualTo("curador");
    }

    @Test
    void expiraEmDuasHoras() {
        assertThat(tokens.emitir("curador").expiraEm()).isEqualTo(AGORA.plus(Duration.ofHours(2)));
    }

    @Test
    void tokenVencidoERecusadoComoVencido() {
        String antigo = servico(CHAVE, AGORA.minus(Duration.ofHours(3))).emitir("curador").token();
        assertThatThrownBy(() -> tokens.usuarioDo(antigo))
                .isInstanceOfSatisfying(TokenRecusado.class,
                        e -> assertThat(e.motivo()).isEqualTo(TokenRecusado.Motivo.VENCIDO));
    }

    @Test
    void tokenAdulteradoOuDeOutraChaveEInvalido() {
        String token = tokens.emitir("curador").token();
        /* Troca o 1º caractere da assinatura (o último caractere do base64 pode ser só enchimento). */
        int inicio = token.lastIndexOf('.') + 1;
        char trocado = token.charAt(inicio) == 'A' ? 'B' : 'A';
        String adulterado = token.substring(0, inicio) + trocado + token.substring(inicio + 1);
        String deOutraChave = servico("outra-chave-de-teste-com-mais-de-32-caracteres", AGORA)
                .emitir("curador").token();

        for (String recusado : new String[] {adulterado, deOutraChave, "abc", ""}) {
            assertThatThrownBy(() -> tokens.usuarioDo(recusado))
                    .as("token %s", recusado)
                    .isInstanceOfSatisfying(TokenRecusado.class,
                            e -> assertThat(e.motivo()).isEqualTo(TokenRecusado.Motivo.INVALIDO));
        }
    }

    @Test
    void chaveAusenteImpedeASubida() {
        assertThatThrownBy(() -> servico(null, AGORA))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(ServicoDeTokens.CONFIGURACAO_AUSENTE);
    }

    @Test
    void chaveCurtaImpedeASubida() {
        assertThatThrownBy(() -> servico("curta-demais", AGORA))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("token.chave deve ter pelo menos 32 caracteres.");
    }
}
