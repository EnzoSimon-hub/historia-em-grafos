package br.historiaemgrafos.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/**
 * Ponto de entrada da API REST do História em Grafos.
 *
 * O Spring Security, sozinho, criaria um usuário "user" com uma senha sorteada a cada subida.
 * Aqui o único login é o do curador (seguranca/SessaoService), então esse usuário é desligado.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiApplication.class, args);
    }
}
