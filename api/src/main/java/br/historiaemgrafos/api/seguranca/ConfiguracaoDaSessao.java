package br.historiaemgrafos.api.seguranca;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Liga as propriedades curador.* e token.* e fornece o relógio usado para emitir
 * e conferir tokens (um bean próprio deixa os testes usarem um relógio parado).
 */
@Configuration
@EnableConfigurationProperties({ConfiguracaoDoToken.class, CredencialDoCurador.class})
public class ConfiguracaoDaSessao {

    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }
}
