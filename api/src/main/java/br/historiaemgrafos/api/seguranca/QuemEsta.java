package br.historiaemgrafos.api.seguranca;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** O login de quem fez a requisição atual (posto pelo FiltroDeToken), ou null para visitante. */
public final class QuemEsta {

    private QuemEsta() {
    }

    public static String login() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        return autenticacao == null || !autenticacao.isAuthenticated() ? null : autenticacao.getName();
    }
}
