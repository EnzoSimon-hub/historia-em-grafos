package br.historiaemgrafos.api.personagem;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corpo aceito no POST e no PUT. Não tem {@code id}: o identificador vem da URL
 * (PUT) ou é gerado pela API (POST); um {@code id} enviado no JSON é ignorado.
 * Textos chegam aparados; opcional vazio vira null.
 */
public record PersonagemEntrada(
        @NotBlank(message = "é obrigatório")
        @Size(min = 2, max = 120, message = "deve ter entre 2 e 120 caracteres")
        String nome,

        @Size(max = 80, message = "deve ter no máximo 80 caracteres")
        String dinastia,

        Integer nascimento,

        Integer morte,

        @Size(max = 80, message = "deve ter no máximo 80 caracteres")
        String regiao,

        @Size(max = 300, message = "deve ter no máximo 300 caracteres")
        String fonte) {

    public PersonagemEntrada {
        nome = nome == null ? null : nome.trim();
        dinastia = opcional(dinastia);
        regiao = opcional(regiao);
        fonte = opcional(fonte);
    }

    private static String opcional(String texto) {
        if (texto == null) return null;
        String aparado = texto.trim();
        return aparado.isEmpty() ? null : aparado;
    }
}
