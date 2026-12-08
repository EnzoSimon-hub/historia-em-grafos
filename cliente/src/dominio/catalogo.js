/*
 * Perguntas ao catálogo de relações (GET /api/relacoes/tipos), usadas na tela
 * "Nova relação" para só oferecer combinações que a API aceita.
 * Cada item do catálogo: { tipo, origem, destino } — origem e destino são espécies.
 * GOVERNOU aparece duas vezes (Personagem → Personagem e Personagem → Local).
 */

/** Tipos que uma espécie pode originar, sem repetição, na ordem do catálogo. */
export function tiposPermitidos(tipos, especieOrigem) {
  const nomes = tipos.filter((regra) => regra.origem === especieOrigem).map((regra) => regra.tipo);
  return [...new Set(nomes)];
}

/** Espécies que podem ser destino de `tipo` saindo de `especieOrigem`. */
export function especiesDeDestino(tipos, especieOrigem, tipo) {
  return tipos.filter((regra) => regra.origem === especieOrigem && regra.tipo === tipo).map((regra) => regra.destino);
}
