package br.historiaemgrafos.api.contribuicao;

/** Ciclo de uma contribuição: espera na fila até o curador aprovar ou recusar. */
public enum Estado { PENDENTE, APROVADA, RECUSADA }
