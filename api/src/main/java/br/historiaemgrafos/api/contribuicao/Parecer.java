package br.historiaemgrafos.api.contribuicao;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Parecer da IA auditora sobre uma contribuição. Não é nota nem sim/não: é uma categoria
 * com a evidência que a sustenta — quem decide continua sendo o curador.
 *
 * @param veredito  CONFIRMADO, CONTRADITO, SEM_DADOS ou INDISPONIVEL
 * @param entidades nome no acervo → id no Wikidata (Q...)
 */
public record Parecer(String veredito, String explicacao, List<Evidencia> evidencias,
                      Map<String, String> entidades, Instant quando) {

    /** Uma afirmação do Wikidata citada no parecer. */
    public record Evidencia(String id, String afirmacao, String referencia, String url) {
    }

    public static Parecer indisponivel(String motivo, Instant quando) {
        return new Parecer("INDISPONIVEL", motivo, List.of(), Map.of(), quando);
    }

    /** Ordem na fila: o que precisa de atenção primeiro. Sem parecer vai por último. */
    public static int prioridade(Parecer p) {
        if (p == null) return 4;
        return switch (p.veredito()) {
            case "CONTRADITO" -> 0;
            case "CONFIRMADO" -> 1;
            case "SEM_DADOS" -> 2;
            default -> 3;
        };
    }
}
