package br.historiaemgrafos.api.seguranca;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Propriedades token.* : a chave que assina os tokens (fica em api/config/local.properties,
 * fora do Git) e quanto tempo cada token vale.
 */
@ConfigurationProperties("token")
public record ConfiguracaoDoToken(String chave, Duration validade) {

    public ConfiguracaoDoToken {
        if (validade == null) {
            validade = Duration.ofHours(2);
        }
    }
}
