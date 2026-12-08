package br.historiaemgrafos.api.seguranca;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A configuração do curador é conferida na subida, com mensagens em português. */
class SessaoServiceTest {

    private final ServicoDeTokens tokens = new ServicoDeTokens(
            new ConfiguracaoDoToken("chave-de-teste-com-mais-de-32-caracteres", Duration.ofHours(2)), Clock.systemUTC());

    private SessaoService com(String senha) {
        return new SessaoService(new CredencialDoCurador("curador", senha), tokens, null);
    }

    @Test
    void senhaAusenteImpedeASubida() {
        assertThatThrownBy(() -> com(" "))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(ServicoDeTokens.CONFIGURACAO_AUSENTE);
    }

    /* O BCrypt só aceita até 72 bytes; acima disso o Spring falharia com um erro em inglês. */
    @Test
    void senhaLongaDemaisImpedeASubidaComMensagemClara() {
        assertThatThrownBy(() -> com("x".repeat(73)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("curador.senha deve ter no máximo 72 bytes (72 letras sem acento).");
        assertThatCode(() -> com("x".repeat(72))).doesNotThrowAnyException();
    }
}
