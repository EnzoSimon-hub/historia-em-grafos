package br.historiaemgrafos.api.participacao;

import jakarta.validation.constraints.Size;

/** Corpo (opcional) do PUT que vincula um personagem a um evento. Descrição vazia vira null. */
public record ParticipacaoEntrada(
        @Size(max = 300, message = "deve ter no máximo 300 caracteres")
        String descricao,

        @Size(max = 300, message = "deve ter no máximo 300 caracteres")
        String fonte) {

    public ParticipacaoEntrada {
        if (descricao != null) {
            descricao = descricao.trim();
            if (descricao.isEmpty()) descricao = null;
        }
        if (fonte != null) {
            fonte = fonte.trim();
            if (fonte.isEmpty()) fonte = null;
        }
    }
}
