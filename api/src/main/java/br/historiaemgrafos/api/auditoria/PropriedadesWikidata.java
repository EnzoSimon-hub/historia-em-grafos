package br.historiaemgrafos.api.auditoria;

import java.util.List;

/**
 * Tipo de relação do acervo → propriedades do Wikidata que podem confirmá-la ou
 * contradizê-la. Tipos sem propriedade direta só usam as afirmações diretas entre as pontas.
 */
public final class PropriedadesWikidata {

    /** Nascimento, morte, início, fim e ponto no tempo: para criar/editar entidades. */
    public static final List<String> DATAS = List.of("P569", "P570", "P580", "P582", "P585");

    private PropriedadesWikidata() {
    }

    public static List<String> para(String tipo, String origem, String destino) {
        return switch (tipo) {
            case "PAI_DE" -> List.of("P22", "P40");
            case "NASCEU_EM" -> List.of("P19");
            case "MORREU_EM" -> List.of("P20");
            case "VIVEU_EM" -> List.of("P551");
            case "GOVERNOU" -> "Local".equals(destino) ? List.of("P39") : List.of();
            case "PARTICIPOU_DA" -> List.of("P1344", "P710");
            case "HOUVE_A" -> List.of("P276");
            case "CONTEM" -> List.of("P131", "P150");
            case "CAUSOU" -> List.of("P828", "P1542");
            case "PRECEDEU" -> List.of("P156", "P155");
            default -> List.of();
        };
    }
}
