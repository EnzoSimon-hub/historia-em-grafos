package br.historiaemgrafos.api.contribuicao;

import br.historiaemgrafos.api.historico.Operacao;
import tools.jackson.databind.JsonNode;

/**
 * Corpo do POST /api/contribuicoes: a operação, o alvo (id da entidade, nas edições) e os
 * dados no mesmo formato da rota direta — a fonte vai em {@code dados.fonte}.
 */
public record ContribuicaoEntrada(Operacao operacao, String alvo, JsonNode dados) {

    public ContribuicaoEntrada {
        alvo = alvo == null || alvo.isBlank() ? null : alvo.trim();
    }
}
