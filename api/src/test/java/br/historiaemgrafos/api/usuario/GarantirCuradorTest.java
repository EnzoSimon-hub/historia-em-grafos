package br.historiaemgrafos.api.usuario;

import br.historiaemgrafos.api.seguranca.CredencialDoCurador;
import br.historiaemgrafos.api.seguranca.ServicoDeTokens;

import org.junit.jupiter.api.Test;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A configuração do curador é conferida na subida, com mensagens em português. */
class GarantirCuradorTest {

    private GarantirCurador com(String senha) {
        return new GarantirCurador(new CredencialDoCurador("curador", senha), null, Clock.systemUTC());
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
