import { useEffect, useRef } from 'react';
import { DataSet, Network } from 'vis-network/standalone';

/*
 * Desenho do grafo com a biblioteca vis-network. O React não sabe desenhar
 * em <canvas>: este componente só reserva uma <div> e, num useEffect, entrega
 * a div, os nós e as arestas à biblioteca. Quando os elementos mudam (filtro),
 * o desenho antigo é destruído e um novo é criado; ao sair da página, também.
 *
 * aoEscolher({ grupo: 'no' | 'aresta', dados }) ao clicar num nó ou aresta;
 * aoEscolher(null) ao clicar no fundo.
 */

const OPCOES = {
  /* Física: os nós se repelem e cada aresta puxa como uma mola. Arrastar um nó
     arrasta os vizinhos, e a rede se acomoda de novo ao soltar. */
  physics: {
    solver: 'forceAtlas2Based',
    forceAtlas2Based: { gravitationalConstant: -90, centralGravity: 0.008, springLength: 130, springConstant: 0.06, avoidOverlap: 0.5 },
    stabilization: { iterations: 250 }
  },
  /* Semente fixa: a mesma posição de partida, então o desenho sai igual a cada abertura. */
  layout: { randomSeed: 8 },
  nodes: {
    font: { color: '#e8e4f0', face: 'Inter, sans-serif', size: 13, multi: false },
    borderWidth: 1.6,
    borderWidthSelected: 3,
    margin: { top: 8, bottom: 8, left: 12, right: 12 },
    shadow: { enabled: true, color: 'rgba(0,0,0,0.55)', size: 10, x: 0, y: 3 },
    widthConstraint: { maximum: 170 }
  },
  edges: {
    arrows: { to: { enabled: true, scaleFactor: 0.6 } },
    color: { color: '#4a4560', highlight: '#c9a84c', hover: '#8a7a50', inherit: false },
    width: 1.4,
    selectionWidth: 1.2,
    smooth: { enabled: true, type: 'curvedCW', roundness: 0.15 },
    font: { color: '#8a7a50', face: 'Consolas, monospace', size: 10, align: 'middle', strokeWidth: 0, background: '#0d0d18' }
  },
  interaction: { hover: true, tooltipDelay: 150, navigationButtons: false, keyboard: false, zoomView: true, dragView: true }
};

const APAGADO = 0.15;

/*
 * A física não sabe o formato da tela e costuma entregar o desenho em pé. Numa área
 * larga, trocar x por y deita o desenho e ele cabe bem maior. As distâncias entre os
 * nós não mudam, então a física continua em equilíbrio.
 */
function deitarSeCouber(rede, area) {
  const posicoes = Object.entries(rede.getPositions());
  const extensao = (eixo) => {
    const valores = posicoes.map(([, posicao]) => posicao[eixo]);
    return Math.max(...valores) - Math.min(...valores);
  };
  if (area.clientWidth > area.clientHeight && extensao('y') > extensao('x')) {
    posicoes.forEach(([id, { x, y }]) => rede.moveNode(id, y, x));
  }
  /* Sem o limite maior, a biblioteca nunca passa do tamanho original, mesmo sobrando tela. */
  rede.fit({ maxZoomLevel: 1.5 });
}

export function Grafo({ elementos, aoEscolher }) {
  const area = useRef(null);
  /* A função pode mudar a cada render; a referência evita recriar o desenho por isso. */
  const escolher = useRef(aoEscolher);
  escolher.current = aoEscolher;

  useEffect(() => {
    const nos = new DataSet(elementos.nos);
    const arestas = new DataSet(elementos.arestas);
    const rede = new Network(area.current, { nodes: nos, edges: arestas }, OPCOES);

    rede.once('stabilizationIterationsDone', () => deitarSeCouber(rede, area.current));

    /* Destaque: o nó escolhido e os vizinhos acesos, o resto apagado. */
    function acender(escolhido) {
      const vizinhos = escolhido ? new Set([escolhido, ...rede.getConnectedNodes(escolhido)]) : null;
      nos.update(elementos.nos.map(({ id }) => ({ id, opacity: !vizinhos || vizinhos.has(id) ? 1 : APAGADO })));
      arestas.update(elementos.arestas.map(({ id, from, to }) => ({
        id, color: { opacity: !escolhido || from === escolhido || to === escolhido ? 1 : APAGADO }
      })));
    }

    rede.on('click', ({ nodes, edges }) => {
      if (nodes.length > 0) {
        acender(nodes[0]);
        escolher.current({ grupo: 'no', dados: elementos.nos.find((n) => n.id === nodes[0]) });
      } else if (edges.length > 0) {
        acender(null);
        escolher.current({ grupo: 'aresta', dados: elementos.arestas.find((a) => a.id === edges[0]) });
      } else {
        acender(null);
        escolher.current(null);
      }
    });

    return () => rede.destroy();
  }, [elementos]);

  return (
    <div ref={area} className="grafo" role="img"
         aria-label="Desenho do grafo de conexões. A mesma rede está listada em texto abaixo." />
  );
}
