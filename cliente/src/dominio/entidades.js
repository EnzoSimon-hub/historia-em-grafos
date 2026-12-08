/*
 * O que o cliente sabe sobre as três espécies de entidade do acervo.
 * O campo `entidade` vem da API em cada nó do grafo e em cada ponta de relação.
 */

export const ESPECIES = ['Personagem', 'Evento', 'Local'];

const CAMINHO = { Personagem: '/personagens', Evento: '/eventos', Local: '/locais' };

/** Endereço da ficha: { id: 'LOC-0001', entidade: 'Local' } → '/locais/LOC-0001'. */
export function rotaDa({ id, entidade }) {
  return `${CAMINHO[entidade]}/${id}`;
}

/** Totais do acervo a partir do grafo: quantas entidades de cada espécie e quantas relações. */
export function contarAcervo(grafo) {
  const totais = { Personagem: 0, Evento: 0, Local: 0, relacoes: grafo.arestas.length };
  for (const no of grafo.nos) totais[no.entidade] += 1;
  return totais;
}
