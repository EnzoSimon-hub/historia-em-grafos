package br.historiaemgrafos.api.evento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Corpo aceito no POST e no PUT de eventos. Sem {@code id}: ele vem da URL (PUT)
 * ou é gerado pela API (POST). Textos chegam aparados; opcional vazio vira null.
 */
public record EventoEntrada(
        @NotBlank(message = "é obrigatório")
        @Size(min = 2, max = 120, message = "deve ter entre 2 e 120 caracteres")
        String nome,

        @Size(max = 40, message = "deve ter no máximo 40 caracteres")
        String data,

        @Size(max = 500, message = "deve ter no máximo 500 caracteres")
        String descricao,

        @Size(max = 300, message = "deve ter no máximo 300 caracteres")
        String fonte) {

    /** Ordem dos campos nas respostas de erro. */
    static final List<String> ORDEM = List.of("nome", "data", "descricao", "fonte");

    public EventoEntrada {
        nome = nome == null ? null : nome.trim();
        data = opcional(data);
        descricao = opcional(descricao);
        fonte = opcional(fonte);
    }

    private static String opcional(String texto) {
        if (texto == null) return null;
        String aparado = texto.trim();
        return aparado.isEmpty() ? null : aparado;
    }
}
