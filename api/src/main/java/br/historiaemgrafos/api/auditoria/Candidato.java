package br.historiaemgrafos.api.auditoria;

/** Um item do Wikidata que pode ser a entidade do acervo; os anos servem para desempatar. */
public record Candidato(String qid, String rotulo, String descricao, Integer nascimento, Integer morte) {
}
