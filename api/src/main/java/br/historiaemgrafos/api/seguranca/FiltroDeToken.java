package br.historiaemgrafos.api.seguranca;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import br.historiaemgrafos.api.usuario.Usuario;
import br.historiaemgrafos.api.usuario.UsuarioRepository;

import java.io.IOException;
import java.util.List;

/**
 * Lê o cabeçalho "Authorization: Bearer <token>" de cada requisição.
 *
 * Token válido de uma conta que existe: a requisição passa a ser dessa conta, com a
 * autoridade ROLE_<PAPEL>. O papel é lido do banco a cada requisição (não vai no token),
 * para rebaixar alguém valer na hora. Qualquer outro caso: a requisição
 * segue como de visitante — se for uma leitura, nada muda; se for uma escrita, as regras
 * da ConfiguracaoDeSeguranca a barram e o PortaoDeAcesso responde 401. O motivo da recusa
 * fica anotado na requisição para o 401 dizer se a sessão expirou ou é inválida.
 */
public class FiltroDeToken extends OncePerRequestFilter {

    /** Atributo da requisição com o {@link TokenRecusado.Motivo}, quando houve cabeçalho e ele não serviu. */
    public static final String MOTIVO = FiltroDeToken.class.getName() + ".motivo";

    private static final String PREFIXO = "Bearer ";

    private final ServicoDeTokens tokens;
    private final UsuarioRepository usuarios;

    public FiltroDeToken(ServicoDeTokens tokens, UsuarioRepository usuarios) {
        this.tokens = tokens;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta, FilterChain cadeia)
            throws ServletException, IOException {
        String cabecalho = requisicao.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecalho != null) {
            if (cabecalho.startsWith(PREFIXO)) {
                try {
                    String login = tokens.usuarioDo(cabecalho.substring(PREFIXO.length()));
                    usuarios.buscar(login).ifPresentOrElse(FiltroDeToken::autenticar,
                            () -> requisicao.setAttribute(MOTIVO, TokenRecusado.Motivo.INVALIDO));
                } catch (TokenRecusado e) {
                    requisicao.setAttribute(MOTIVO, e.motivo());
                }
            } else {
                requisicao.setAttribute(MOTIVO, TokenRecusado.Motivo.INVALIDO);
            }
        }
        cadeia.doFilter(requisicao, resposta);
    }

    private static void autenticar(Usuario usuario) {
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                usuario.login(), null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.papel().name()))));
        SecurityContextHolder.setContext(contexto);
    }
}
