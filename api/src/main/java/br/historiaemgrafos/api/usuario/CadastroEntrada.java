package br.historiaemgrafos.api.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Locale;

/** Corpo do POST /api/usuarios. O login chega aparado e em minúsculas. */
public record CadastroEntrada(
        @NotBlank(message = "é obrigatório")
        @Pattern(regexp = "[a-z0-9._]{3,30}", message = "deve ter de 3 a 30 letras, números, ponto ou sublinhado")
        String login,

        @NotBlank(message = "é obrigatório")
        @Size(min = 2, max = 80, message = "deve ter entre 2 e 80 caracteres")
        String nome,

        @NotBlank(message = "é obrigatória")
        String senha) {

    static final List<String> ORDEM = List.of("login", "nome", "senha");

    public CadastroEntrada {
        login = login == null ? null : login.trim().toLowerCase(Locale.ROOT);
        nome = nome == null ? null : nome.trim();
    }
}
