package br.historiaemgrafos.api.erro;

import org.neo4j.driver.exceptions.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import br.historiaemgrafos.api.seguranca.CredenciaisInvalidasException;
import br.historiaemgrafos.api.seguranca.PortaoDeAcesso;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;

/**
 * Ponto único de tratamento de erros: toda falha vira uma resposta
 * application/problem+json (RFC 9457) com type, title, status, detail e instance.
 */
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Object> recursoNaoEncontrado(RecursoNaoEncontradoException ex, WebRequest request) {
        return problema(HttpStatus.NOT_FOUND, "Recurso não encontrado", ex.getMessage(), new HttpHeaders(), request);
    }

    @ExceptionHandler(DadosInvalidosException.class)
    public ResponseEntity<Object> dadosInvalidos(DadosInvalidosException ex, WebRequest request) {
        ProblemDetail corpo = corpo(HttpStatus.BAD_REQUEST, "Dados inválidos", ex.getMessage(), request);
        corpo.setProperty("erros", ex.getErros());
        return ResponseEntity.badRequest().body(corpo);
    }

    /** Conflito com o que já está gravado (login em uso, contribuição já decidida...). */
    @ExceptionHandler(ConflitoException.class)
    public ResponseEntity<Object> conflitoDeNegocio(ConflitoException ex, WebRequest request) {
        ProblemDetail corpo = corpo(HttpStatus.CONFLICT, "Conflito", ex.getMessage(), request);
        if (!ex.getErros().isEmpty()) {
            corpo.setProperty("erros", ex.getErros());
        }
        return ResponseEntity.status(HttpStatus.CONFLICT).body(corpo);
    }

    /** Login com usuário ou senha errados (Etapa 08). Mesmo formato do 401 do PortaoDeAcesso. */
    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<Object> credenciaisInvalidas(CredenciaisInvalidasException ex, WebRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return problema(HttpStatus.UNAUTHORIZED, PortaoDeAcesso.TITULO, ex.getMessage(), headers, request);
    }

    /** Neo4j desligado ou inacessível: o problema é temporário e não é do cliente. */
    @ExceptionHandler({DataAccessResourceFailureException.class, ServiceUnavailableException.class})
    public ResponseEntity<Object> bancoIndisponivel(Exception ex, WebRequest request) {
        log.warn("Neo4j indisponível: {}", ex.getMessage());
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "Serviço indisponível",
                "O banco de dados não está acessível no momento. Tente novamente.", new HttpHeaders(), request);
    }

    /** Restrição do banco violada (id repetido): o pedido conflita com o que já está gravado. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> conflito(DataIntegrityViolationException ex, WebRequest request) {
        log.warn("Restrição do banco violada: {}", ex.getMessage());
        return problema(HttpStatus.CONFLICT, "Conflito",
                "O registro conflita com outro já gravado. Tente novamente.", new HttpHeaders(), request);
    }

    /**
     * Qualquer outra falha: registra no log e responde sem expor detalhes internos.
     * Se no fundo a causa for o banco fora do ar (exceção embrulhada), responde 503.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> erroInesperado(Exception ex, WebRequest request) {
        if (BancoIndisponivel.causou(ex)) {
            return bancoIndisponivel(ex, request);
        }
        log.error("Erro inesperado em {}", caminho(request), ex);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
                "Ocorreu um erro inesperado no servidor.", new HttpHeaders(), request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(
            HttpRequestMethodNotSupportedException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return problema(HttpStatus.METHOD_NOT_ALLOWED, "Método não permitido",
                "O método " + ex.getMethod() + " não é aceito em " + caminho(request) + ".", headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return problema(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido",
                "O corpo deve ser um JSON válido, com números nos campos de ano.", headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return problema(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de conteúdo não suportado",
                "Envie o corpo como application/json.", headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(
            NoResourceFoundException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return problema(HttpStatus.NOT_FOUND, "Rota não encontrada",
                "Não existe a rota " + caminho(request) + ".", headers, request);
    }

    /** Monta a resposta padronizada. */
    protected ResponseEntity<Object> problema(HttpStatus status, String titulo, String detalhe,
                                              HttpHeaders headers, WebRequest request) {
        return ResponseEntity.status(status).headers(headers).body(corpo(status, titulo, detalhe, request));
    }

    protected ProblemDetail corpo(HttpStatus status, String titulo, String detalhe, WebRequest request) {
        ProblemDetail corpo = ProblemDetail.forStatusAndDetail(status, detalhe);
        corpo.setTitle(titulo);
        corpo.setInstance(URI.create(caminho(request)));
        return corpo;
    }

    protected static String caminho(WebRequest request) {
        if (request instanceof ServletWebRequest servlet) {
            return servlet.getRequest().getRequestURI();
        }
        return "";
    }
}
