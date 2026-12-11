package br.historiaemgrafos.api.auditoria;

import static org.assertj.core.api.Assertions.assertThat;

import com.anthropic.core.JsonValue;
import com.anthropic.core.http.Headers;
import com.anthropic.errors.NotFoundException;
import com.anthropic.errors.UnauthorizedException;
import java.io.UncheckedIOException;
import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.Test;

/* Sem chave nenhuma, o SDK não acusa a falta: manda a requisição sem cabeçalho e a Anthropic
   responde 401 "x-api-key header is required". Isso é "sem credencial", não "recusada". */
class EstadoDaCredencialTest {

    private static UnauthorizedException nao401(String mensagem) {
        return UnauthorizedException.builder()
                .headers(Headers.builder().build())
                .body(JsonValue.from(Map.of("type", "error",
                        "error", Map.of("type", "authentication_error", "message", mensagem))))
                .build();
    }

    @Test
    void semChaveNenhumaESemCredencial() {
        assertThat(JuizClaude.estadoDe(nao401("x-api-key header is required")))
                .isEqualTo(EstadoDaCredencial.SEM_CREDENCIAL);
    }

    @Test
    void chaveInvalidaERecusada() {
        assertThat(JuizClaude.estadoDe(nao401("invalid x-api-key")))
                .isEqualTo(EstadoDaCredencial.RECUSADA);
    }

    @Test
    void modeloInexistenteERedeCaida() {
        assertThat(JuizClaude.estadoDe(NotFoundException.builder().headers(Headers.builder().build())
                .body(JsonValue.from(Map.of())).build())).isEqualTo(EstadoDaCredencial.MODELO_INDISPONIVEL);
        assertThat(JuizClaude.estadoDe(new UncheckedIOException(new IOException("rede"))))
                .isEqualTo(EstadoDaCredencial.SEM_CONEXAO);
    }
}
