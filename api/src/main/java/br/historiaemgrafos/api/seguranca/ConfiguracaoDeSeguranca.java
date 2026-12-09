package br.historiaemgrafos.api.seguranca;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Quem pode fazer o quê (proposta, seção 8 — regra transversal de autorização):
 *
 *   GET, HEAD, OPTIONS     → qualquer pessoa (leitura pública);
 *   POST /api/sessao       → qualquer pessoa (é o próprio login);
 *   POST /api/usuarios     → qualquer pessoa (cadastro: a conta nasce novata);
 *   todo o resto           → só com token de curador válido.
 *
 * A API não guarda sessão no servidor: cada requisição traz o seu token. Por isso cookies,
 * CSRF, formulário de login e "lembrar a última página" do Spring Security ficam desligados.
 */
@Configuration
public class ConfiguracaoDeSeguranca {

    @Bean
    SecurityFilterChain regras(HttpSecurity http, ServicoDeTokens tokens, PortaoDeAcesso portao) throws Exception {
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
                .requestMatchers(HttpMethod.GET, "/**").permitAll()
                .requestMatchers(HttpMethod.HEAD, "/**").permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(erros -> erros.authenticationEntryPoint(portao))
            /* Criado aqui (e não como @Component) para não ser registrado também como filtro comum. */
            .addFilterBefore(new FiltroDeToken(tokens), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
