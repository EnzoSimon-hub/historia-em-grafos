package br.historiaemgrafos.api.relacao;

import java.util.List;
import java.util.Optional;

/**
 * O catálogo de relações da proposta (Etapa 01, seção 6.4), num lugar só.
 *
 * É a única fonte dos tipos aceitos e dos pares permitidos: a validação, a carga inicial
 * e a rota GET /api/relacoes/tipos (que o React usa para montar o formulário) leem daqui.
 * Para acrescentar um tipo novo basta uma linha nesta lista — o banco não muda.
 */
public final class Catalogo {

    static final String PERSONAGEM = "Personagem";
    static final String EVENTO = "Evento";
    static final String LOCAL = "Local";

    static final String RELACIONADO_A = "RELACIONADO_A";
    static final String LIGADO_A_LOCAL = "LIGADO_A_LOCAL";
    static final String PARTICIPOU_DA = "PARTICIPOU_DA";
    static final String HOUVE_A = "HOUVE_A";
    static final String CONTEM = "CONTEM";

    /** Todas as arestas de relação, no formato de um padrão Cypher ("A|B|C"). */
    public static final String TODAS_AS_ARESTAS =
            String.join("|", RELACIONADO_A, LIGADO_A_LOCAL, PARTICIPOU_DA, HOUVE_A, CONTEM);

    private static final List<RegraDoCatalogo> REGRAS = List.of(
            new RegraDoCatalogo("PAI_DE", PERSONAGEM, PERSONAGEM, RELACIONADO_A),
            new RegraDoCatalogo("LUTOU_CONTRA", PERSONAGEM, PERSONAGEM, RELACIONADO_A),
            new RegraDoCatalogo("ALIOU_SE_COM", PERSONAGEM, PERSONAGEM, RELACIONADO_A),
            new RegraDoCatalogo("GOVERNOU", PERSONAGEM, PERSONAGEM, RELACIONADO_A),
            new RegraDoCatalogo("CAUSOU", EVENTO, EVENTO, RELACIONADO_A),
            new RegraDoCatalogo("PRECEDEU", EVENTO, EVENTO, RELACIONADO_A),
            new RegraDoCatalogo("INSPIROU", EVENTO, EVENTO, RELACIONADO_A),
            new RegraDoCatalogo("REVERTEU", EVENTO, EVENTO, RELACIONADO_A),
            new RegraDoCatalogo("NASCEU_EM", PERSONAGEM, LOCAL, LIGADO_A_LOCAL),
            new RegraDoCatalogo("MORREU_EM", PERSONAGEM, LOCAL, LIGADO_A_LOCAL),
            new RegraDoCatalogo("VIVEU_EM", PERSONAGEM, LOCAL, LIGADO_A_LOCAL),
            new RegraDoCatalogo("GOVERNOU", PERSONAGEM, LOCAL, LIGADO_A_LOCAL),
            new RegraDoCatalogo("PARTICIPOU_DA", PERSONAGEM, EVENTO, PARTICIPOU_DA),
            new RegraDoCatalogo("HOUVE_A", LOCAL, EVENTO, HOUVE_A),
            new RegraDoCatalogo("CONTEM", LOCAL, LOCAL, CONTEM));

    private Catalogo() {
    }

    public static List<RegraDoCatalogo> regras() {
        return REGRAS;
    }

    public static boolean conhece(String tipo) {
        return REGRAS.stream().anyMatch(r -> r.tipo().equals(tipo));
    }

    /** As regras de um tipo: quase sempre uma; GOVERNOU tem duas (vale para pessoa e para lugar). */
    public static List<RegraDoCatalogo> regrasDo(String tipo) {
        return REGRAS.stream().filter(r -> r.tipo().equals(tipo)).toList();
    }

    /** A regra que liga este tipo a este par de espécies, se o catálogo permitir. */
    public static Optional<RegraDoCatalogo> regraPara(String tipo, String origem, String destino) {
        return REGRAS.stream()
                .filter(r -> r.tipo().equals(tipo) && r.origem().equals(origem) && r.destino().equals(destino))
                .findFirst();
    }
}
