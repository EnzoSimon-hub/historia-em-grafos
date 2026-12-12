package br.historiaemgrafos.api.seguranca;

import br.historiaemgrafos.api.usuario.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Quem pode fazer o quê (proposta, seção 8 — regra transversal de autorização), nesta ordem:
 *
 *   POST /api/sessao, POST /api/usuarios  → qualquer pessoa (login e cadastro);
 *   rotas do curador (pessoas, histórico, configurações,
 *     aprovar/recusar/auditar contribuições) → só CURADOR;
 *   /api/contribuicoes e /api/contribuicoes/** → qualquer conta logada (cada um vê as suas);
 *   demais GET, HEAD, OPTIONS              → qualquer pessoa (leitura pública);
 *   todo o resto (escritas do acervo)      → CONFIAVEL ou CURADOR (novato recebe 403).
 *
 * A API não guarda sessão no servidor: cada requisição traz o seu token. Por isso cookies,
 * CSRF, formulário de login e "lembrar a última página" do Spring Security ficam desligados.
 */
@Configuration
public class ConfiguracaoDeSeguranca {

    private static final PathPatternRequestMatcher.Builder CAMINHO = PathPatternRequestMatcher.withDefaults();

    /** Rotas que só o curador usa. Também decide a mensagem do 403 (ver {@link AcessoNegado}). */
    static final RequestMatcher DO_CURADOR = new OrRequestMatcher(
            CAMINHO.matcher(HttpMethod.GET, "/api/usuarios"),
            CAMINHO.matcher(HttpMethod.PUT, "/api/usuarios/*/papel"),
            CAMINHO.matcher(HttpMethod.POST, "/api/usuarios/*/desfazer"),
            CAMINHO.matcher(HttpMethod.GET, "/api/historico"),
            CAMINHO.matcher(HttpMethod.POST, "/api/contribuicoes/*/aprovar"),
            CAMINHO.matcher(HttpMethod.POST, "/api/contribuicoes/*/recusar"),
            CAMINHO.matcher(HttpMethod.POST, "/api/contribuicoes/*/auditar"),
            CAMINHO.matcher(HttpMethod.GET, "/api/configuracoes"),
            CAMINHO.matcher(HttpMethod.PUT, "/api/configuracoes"),
            CAMINHO.matcher(HttpMethod.POST, "/api/configuracoes/credencial/teste"),
            CAMINHO.matcher(HttpMethod.POST, "/api/apresentacao/reiniciar"));

    static boolean rotaDoCurador(HttpServletRequest requisicao) {
        return DO_CURADOR.matches(requisicao);
    }

    @Bean
    SecurityFilterChain regras(HttpSecurity http, ServicoDeTokens tokens, UsuarioRepository usuarios,
                               PortaoDeAcesso portao, AcessoNegado acessoNegado) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .requestCache(AbstractHttpConfigurer::disable)
            .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(regras -> regras
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/sessao").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/usuarios").permitAll()
                .requestMatchers(DO_CURADOR).hasRole("CURADOR")
                .requestMatchers("/api/contribuicoes", "/api/contribuicoes/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/**").permitAll()
                .requestMatchers(HttpMethod.HEAD, "/**").permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .anyRequest().hasAnyRole("CONFIAVEL", "CURADOR"))
            .exceptionHandling(erros -> erros.authenticationEntryPoint(portao).accessDeniedHandler(acessoNegado))
            /* Criado aqui (e não como @Component) para não ser registrado também como filtro comum. */
            .addFilterBefore(new FiltroDeToken(tokens, usuarios), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
