package br.historiaemgrafos.api.historico;

import tools.jackson.databind.JsonNode;

import java.time.Instant;

/** Um registro nas respostas da API, com antes e depois como objetos JSON. */
public record RegistroResposta(String id, Instant quando, Operacao operacao, String alvo, JsonNode antes,
                               JsonNode depois, String login, String contribuicao, boolean desfeito) {
}
