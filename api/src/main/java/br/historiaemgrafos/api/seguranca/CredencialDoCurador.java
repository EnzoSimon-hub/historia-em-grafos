package br.historiaemgrafos.api.seguranca;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Propriedades curador.* : a única conta que pode alterar o acervo (proposta, seção 4). */
@ConfigurationProperties("curador")
public record CredencialDoCurador(String usuario, String senha) {
}
