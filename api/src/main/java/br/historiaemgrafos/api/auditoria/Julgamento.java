package br.historiaemgrafos.api.auditoria;

import java.util.List;

/** O que a IA devolve: categoria, explicação curta e os ids das evidências (E1, E2…) que citou. */
public record Julgamento(String veredito, String explicacao, List<String> evidencias) {
}
