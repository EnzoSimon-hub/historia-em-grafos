package br.historiaemgrafos.api.configuracao;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/** Os ajustes, quantas auditorias automáticas já rodaram hoje e os modelos que podem ser escolhidos. */
public record ConfiguracaoResposta(boolean auditoriaAutomatica, String modelo, int limiteDiario, int usadasHoje,
                                   String alteradoPor, Instant alteradoEm, List<Modelo> modelos) {

    public record Modelo(String id, String nome, double custoEstimadoUsd) {
    }

    public static ConfiguracaoResposta de(Configuracao c, int usadasHoje) {
        List<Modelo> modelos = Arrays.stream(ModeloDaAuditoria.values())
                .map(m -> new Modelo(m.id(), m.nome(), m.custoEstimadoUsd()))
                .toList();
        return new ConfiguracaoResposta(c.auditoriaAutomatica(), c.modelo(), c.limiteDiario(), usadasHoje,
                c.alteradoPor(), c.alteradoEm(), modelos);
    }
}
