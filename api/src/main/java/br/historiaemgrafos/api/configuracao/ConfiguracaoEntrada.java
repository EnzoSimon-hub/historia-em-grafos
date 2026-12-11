package br.historiaemgrafos.api.configuracao;

/** Corpo do PUT /api/configuracoes. Os três campos são obrigatórios. */
public record ConfiguracaoEntrada(Boolean auditoriaAutomatica, String modelo, Integer limiteDiario) {
}
