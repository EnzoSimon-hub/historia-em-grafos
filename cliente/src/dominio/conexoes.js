/*
 * Organiza as relações de uma entidade para a ficha: agrupadas por tipo e
 * direção. A mesma relação aparece nas duas fichas, com a seta trocada:
 *   na de Henrique VII  → "PAI_DE →" Henrique VIII  (sai dele)
 *   na de Henrique VIII → "PAI_DE ←" Henrique VII   (chega nele)
 */

const SETA = { saida: '→', entrada: '←' };

export function agruparConexoes(entidadeId, relacoes) {
  const grupos = new Map();
  for (const { origem, tipo, destino, descricao, fonte = null, autor = null } of relacoes) {
    const direcao = origem.id === entidadeId ? 'saida' : 'entrada';
    const chave = `${tipo}:${direcao}`;
    if (!grupos.has(chave)) grupos.set(chave, { chave, tipo, direcao, rotulo: `${tipo} ${SETA[direcao]}`, itens: [] });
    grupos.get(chave).itens.push({
      vizinho: direcao === 'saida' ? destino : origem,
      descricao,
      fonte,
      autor,
      relacao: { origem: origem.id, tipo, destino: destino.id }
    });
  }
  const lista = [...grupos.values()];
  for (const grupo of lista) grupo.itens.sort((a, b) => a.vizinho.nome.localeCompare(b.vizinho.nome, 'pt-BR'));
  return lista.sort((a, b) => a.tipo.localeCompare(b.tipo) || (a.direcao === 'saida' ? -1 : 1));
}

/** "Fonte: Ives 2004 · por ana", ou "Fonte não informada" (o acervo de exemplo não tem fonte). */
export function textoDaFonte({ fonte, autor }) {
  if (!fonte) return 'Fonte não informada';
  return autor ? `Fonte: ${fonte} · por ${autor}` : `Fonte: ${fonte}`;
}
