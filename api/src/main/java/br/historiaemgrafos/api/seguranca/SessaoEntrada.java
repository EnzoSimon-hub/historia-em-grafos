package br.historiaemgrafos.api.seguranca;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/** Corpo do POST /api/sessao. */
public record SessaoEntrada(
        @NotBlank(message = "é obrigatório") String usuario,
        @NotBlank(message = "é obrigatório") String senha) {

    /** Ordem dos campos nas respostas de erro. */
    static final List<String> ORDEM = List.of("usuario", "senha");
}
