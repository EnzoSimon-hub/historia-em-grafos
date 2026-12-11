package br.historiaemgrafos.api.configuracao;

import java.time.Instant;

/** Os ajustes gerais guardados no nó :Configuracao {id: 'geral'}. alteradoPor/alteradoEm nulos até a 1ª mudança. */
public record Configuracao(boolean auditoriaAutomatica, String modelo, int limiteDiario, String alteradoPor,
                           Instant alteradoEm) {
}
