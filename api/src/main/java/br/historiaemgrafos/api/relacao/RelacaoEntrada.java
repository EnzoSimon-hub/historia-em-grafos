package br.historiaemgrafos.api.relacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Corpo do PUT /api/relacoes (e os parâmetros do DELETE, sem descrição).
 * A relação é identificada pelo trio origem + tipo + destino: não existem duas iguais.
 */
public record RelacaoEntrada(
        @NotBlank(message = "é obrigatório") String origem,
        @NotBlank(message = "é obrigatório") String tipo,
        @NotBlank(message = "é obrigatório") String destino,
        @Size(max = 300, message = "deve ter no máximo 300 caracteres") String descricao,
        @Size(max = 300, message = "deve ter no máximo 300 caracteres") String fonte) {

    /** Ordem dos campos nas respostas de erro. */
    static final List<String> ORDEM = List.of("origem", "tipo", "destino", "descricao", "fonte");

    public RelacaoEntrada {
        origem = aparado(origem);
        tipo = aparado(tipo);
        destino = aparado(destino);
        descricao = aparado(descricao);
        if (descricao != null && descricao.isEmpty()) {
            descricao = null;
        }
        fonte = aparado(fonte);
        if (fonte != null && fonte.isEmpty()) {
            fonte = null;
        }
    }

    private static String aparado(String texto) {
        return texto == null ? null : texto.trim();
    }
}
