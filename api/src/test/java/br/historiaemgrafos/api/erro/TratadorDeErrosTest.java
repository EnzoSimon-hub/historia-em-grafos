package br.historiaemgrafos.api.erro;

import org.junit.jupiter.api.Test;
import org.neo4j.driver.exceptions.ServiceUnavailableException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;

import static org.assertj.core.api.Assertions.assertThat;

/** Casos que o teste de integração não provoca com facilidade: banco fora do ar e falha inesperada. */
class TratadorDeErrosTest {

    private final TratadorDeErros tratador = new TratadorDeErros();
    private final ServletWebRequest request =
            new ServletWebRequest(new MockHttpServletRequest("GET", "/api/personagens"));

    @Test
    void bancoForaDoArViraServicoIndisponivel() {
        ResponseEntity<Object> resposta = tratador.bancoIndisponivel(
                new DataAccessResourceFailureException("Unable to connect to localhost:7687"), request);

        ProblemDetail corpo = (ProblemDetail) resposta.getBody();
        assertThat(resposta.getStatusCode().value()).isEqualTo(503);
        assertThat(corpo.getTitle()).isEqualTo("Serviço indisponível");
        assertThat(corpo.getDetail()).isEqualTo("O banco de dados não está acessível no momento. Tente novamente.");
        assertThat(corpo.getInstance()).hasToString("/api/personagens");
    }

    /* Com o Neo4j desligado, os repositórios não lançam a exceção do driver diretamente:
       ela chega embrulhada numa TransactionSystemException (abrir a sessão falhou). */
    @Test
    void bancoForaDoArEmbrulhadoNaTransacaoViraServicoIndisponivel() {
        ResponseEntity<Object> resposta = tratador.erroInesperado(new TransactionSystemException(
                "Could not open a new Neo4j session",
                new ServiceUnavailableException("Unable to connect to localhost:7687")), request);

        assertThat(resposta.getStatusCode().value()).isEqualTo(503);
        assertThat(((ProblemDetail) resposta.getBody()).getTitle()).isEqualTo("Serviço indisponível");
    }

    @Test
    void bancoForaDoArTraduzidoPeloNeo4jClientViraServicoIndisponivel() {
        ResponseEntity<Object> resposta = tratador.erroInesperado(new TransientDataAccessResourceException(
                "Unable to connect", new ServiceUnavailableException("Unable to connect to localhost:7687")), request);

        assertThat(resposta.getStatusCode().value()).isEqualTo(503);
    }

    /* Restrição de unicidade violada (ex.: dois cadastros simultâneos com o mesmo id). */
    @Test
    void violacaoDeRestricaoViraConflito() {
        ResponseEntity<Object> resposta = tratador.conflito(
                new DataIntegrityViolationException("Node already exists with label `Personagem`"), request);

        ProblemDetail corpo = (ProblemDetail) resposta.getBody();
        assertThat(resposta.getStatusCode().value()).isEqualTo(409);
        assertThat(corpo.getTitle()).isEqualTo("Conflito");
        assertThat(corpo.getDetail()).isEqualTo("O registro conflita com outro já gravado. Tente novamente.");
    }

    @Test
    void erroInesperadoNaoVazaDetalhes() {
        ResponseEntity<Object> resposta = tratador.erroInesperado(new IllegalStateException("segredo interno"), request);

        ProblemDetail corpo = (ProblemDetail) resposta.getBody();
        assertThat(resposta.getStatusCode().value()).isEqualTo(500);
        assertThat(corpo.getTitle()).isEqualTo("Erro interno");
        assertThat(corpo.getDetail()).isEqualTo("Ocorreu um erro inesperado no servidor.").doesNotContain("segredo");
    }
}
