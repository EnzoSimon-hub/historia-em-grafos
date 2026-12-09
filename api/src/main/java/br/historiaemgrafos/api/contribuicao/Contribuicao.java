package br.historiaemgrafos.api.contribuicao;

import br.historiaemgrafos.api.historico.Operacao;

import java.time.Instant;

/**
 * Nó :Contribuicao. {@code dados} é o corpo (JSON) que a rota de escrita receberia;
 * aprovar = passar esse corpo pelo mesmo ponto de escrita de sempre.
 */
public record Contribuicao(String id, Operacao operacao, String alvo, String dados, String fonte, Estado estado,
                           String enviadaPor, Instant criadaEm, Instant decididaEm, String decididaPor,
                           String motivo, String parecer) {
}
