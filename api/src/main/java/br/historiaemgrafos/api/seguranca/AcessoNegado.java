package br.historiaemgrafos.api.seguranca;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Responde 403 quando a conta está logada, mas o papel não permite a ação.
 * Novato numa escrita do acervo é convidado a mandar como contribuição;
 * nas rotas de curador (fila, pessoas, histórico) a mensagem diz que é só dele.
 */
@Component
public class AcessoNegado implements AccessDeniedHandler {

    public static final String TITULO = "Sem permissão";
    public static final String NOVATO = "Novatos enviam mudanças como contribuição, para revisão.";
    public static final String SO_CURADOR = "Só o curador pode fazer isso.";

    private final JsonMapper json;

    public AcessoNegado(JsonMapper json) {
        this.json = json;
    }

    @Override
    public void handle(HttpServletRequest requisicao, HttpServletResponse resposta, AccessDeniedException e)
            throws IOException {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("type", "about:blank");
        corpo.put("title", TITULO);
        corpo.put("status", HttpStatus.FORBIDDEN.value());
        corpo.put("detail", ConfiguracaoDeSeguranca.rotaDoCurador(requisicao) ? SO_CURADOR : NOVATO);
        corpo.put("instance", requisicao.getRequestURI());

        resposta.setStatus(HttpStatus.FORBIDDEN.value());
        resposta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resposta.getWriter().write(json.writeValueAsString(corpo));
    }
}
