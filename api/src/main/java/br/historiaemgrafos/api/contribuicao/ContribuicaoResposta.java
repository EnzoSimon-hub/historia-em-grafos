package br.historiaemgrafos.api.contribuicao;

import br.historiaemgrafos.api.historico.Operacao;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

/**
 * Uma contribuição nas respostas: o que se propõe, quem mandou (com o histórico de
 * aprovadas/recusadas da pessoa), o estado atual do alvo (para mostrar "antes → depois")
 * e o parecer da IA.
 */
public record ContribuicaoResposta(String id, Operacao operacao, String alvo, JsonNode dados, String fonte,
                                   Estado estado, String enviadaPor, int aprovadasDoAutor, int recusadasDoAutor,
                                   Object atual, Instant criadaEm, Instant decididaEm, String decididaPor,
                                   String motivo, Parecer parecer) {
}
