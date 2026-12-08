/*
 * Cytoscape de mentira para os testes: o jsdom não tem <canvas>, e o que
 * interessa testar é o que a tela entrega à biblioteca e como reage aos toques.
 * O preparar.js troca o pacote 'cytoscape' por este arquivo em todos os testes.
 *
 *   const cy = ultimaInstancia();
 *   cy.opcoes.elements          // o que a tela mandou desenhar
 *   act(() => cy.tocarNo({ id: 'PER-0001' }));
 *   cy.destruida                // true depois da limpeza do useEffect
 */

export const instancias = [];
export const ultimaInstancia = () => instancias.at(-1);

function colecao() {
  const c = {
    addClass: () => c,
    removeClass: () => c,
    positions: () => c,
    boundingBox: () => ({ w: 400, h: 200 })
  };
  return c;
}

export default function cytoscapeFalso(opcoes) {
  const ouvintes = [];
  const disparar = (seletor, alvo) => ouvintes
    .filter((o) => o.seletor === seletor || o.seletor === null)
    .forEach((o) => o.fn({ target: alvo }));
  const alvo = (dados) => ({
    data: () => dados,
    closedNeighborhood: colecao,
    connectedEdges: colecao,
    addClass: () => {}
  });

  const cy = {
    opcoes,
    destruida: false,
    on(evento, seletor, fn) {
      if (typeof seletor === 'function') ouvintes.push({ evento, seletor: null, fn: seletor });
      else ouvintes.push({ evento, seletor, fn });
      return cy;
    },
    layout: () => ({ run: () => {} }),
    nodes: colecao,
    elements: colecao,
    fit: () => {},
    destroy() { cy.destruida = true; },
    tocarNo: (dados) => disparar('node', alvo(dados)),
    tocarAresta: (dados) => disparar('edge', alvo(dados)),
    tocarFundo: () => ouvintes.filter((o) => o.seletor === null).forEach((o) => o.fn({ target: cy }))
  };
  instancias.push(cy);
  return cy;
}
