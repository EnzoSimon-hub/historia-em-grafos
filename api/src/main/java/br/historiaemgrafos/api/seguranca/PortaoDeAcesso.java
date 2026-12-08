package br.historiaemgrafos.api.seguranca;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Responde 401 quando uma escrita chega sem um token de curador válido.
 *
 * O Spring Security barra a requisição antes de ela chegar a um Controller, então o
 * TratadorDeErros não a vê: este portão monta a resposta no mesmo formato problem+json.
 */
@Component
public class PortaoDeAcesso implements AuthenticationEntryPoint {

    public static final String TITULO = "Não autenticado";

    private final JsonMapper json;

    public PortaoDeAcesso(JsonMapper json) {
        this.json = json;
    }

    @Override
    public void commence(HttpServletRequest requisicao, HttpServletResponse resposta, AuthenticationException e)
            throws IOException {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("type", "about:blank");
        corpo.put("title", TITULO);
        corpo.put("status", HttpStatus.UNAUTHORIZED.value());
        corpo.put("detail", detalhe(requisicao.getAttribute(FiltroDeToken.MOTIVO)));
        corpo.put("instance", requisicao.getRequestURI());

        resposta.setStatus(HttpStatus.UNAUTHORIZED.value());
        resposta.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        resposta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resposta.getWriter().write(json.writeValueAsString(corpo));
    }

    private static String detalhe(Object motivo) {
        if (motivo == TokenRecusado.Motivo.VENCIDO) {
            return "Sua sessão expirou. Entre de novo.";
        }
        if (motivo == TokenRecusado.Motivo.INVALIDO) {
            return "Sessão inválida. Entre de novo.";
        }
        return "Entre como curador para alterar o acervo.";
    }
}
