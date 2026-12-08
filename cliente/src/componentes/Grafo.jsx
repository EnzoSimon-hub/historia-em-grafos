import { useEffect, useRef } from 'react';
import cytoscape from 'cytoscape';

/*
 * Desenho do grafo com a biblioteca Cytoscape.js. O React não sabe desenhar
 * em <canvas>: este componente só reserva uma <div> e, num useEffect, entrega
 * a div e os elementos à biblioteca. Quando os elementos mudam (filtro), o
 * desenho antigo é destruído e um novo é criado; ao sair da página, também.
 *
 * aoEscolher({ grupo: 'no' | 'aresta', dados }) ao tocar num nó ou aresta;
 * aoEscolher(null) ao tocar no fundo.
 */

const ESTILO = [
  {
    selector: 'node',
    style: {
      label: 'data(rotulo)',
      'text-wrap': 'wrap',
      'text-valign': 'center',
      'text-halign': 'center',
      'font-family': 'Inter, sans-serif',
      'font-size': '13px',
      'line-height': 1.2,
      color: '#e8e4f0',
      'background-color': '#16162a',
      'border-width': 1.6,
      'border-color': 'data(cor)',
      width: 'data(largura)',
      height: 'data(altura)'
    }
  },
  { selector: 'node[entidade = "Personagem"]', style: { shape: 'round-rectangle' } },
  { selector: 'node[entidade = "Evento"], node[entidade = "Local"]', style: { shape: 'ellipse' } },
  {
    selector: 'edge',
    style: {
      width: 1.4,
      'line-color': '#6b6580',
      'target-arrow-color': '#6b6580',
      'target-arrow-shape': 'triangle',
      'curve-style': 'bezier',
      label: 'data(tipo)',
      'font-family': 'Consolas, monospace',
      'font-size': '10px',
      color: '#7a6228',
      'text-rotation': 'autorotate',
      'text-background-color': '#16162a',
      'text-background-opacity': 1,
      'text-background-padding': '2px'
    }
  },
  /* Destaque ao tocar num nó: ele e os vizinhos acesos, o resto apagado. */
  { selector: '.apagado', style: { opacity: 0.12 } },
  { selector: 'node.escolhido', style: { 'border-width': 3 } },
  { selector: 'edge.aceso', style: { 'line-color': '#c9a84c', 'target-arrow-color': '#c9a84c', color: '#c9a84c', width: 2 } }
];

/* Algoritmo de forças "cose": nós se repelem, arestas puxam como molas. Parte da elipse, então sai igual a cada abertura. */
const LAYOUT = {
  name: 'cose', randomize: false, animate: false, fit: false,
  nodeRepulsion: 12000, idealEdgeLength: 110, nodeOverlap: 20, gravity: 0.3, numIter: 2000
};

function limparDestaque(cy) {
  cy.elements().removeClass('apagado aceso escolhido');
}

function destacarVizinhanca(cy, no) {
  limparDestaque(cy);
  cy.elements().addClass('apagado');
  no.closedNeighborhood().removeClass('apagado');
  no.connectedEdges().addClass('aceso');
  no.addClass('escolhido');
}

export function Grafo({ elementos, aoEscolher }) {
  const area = useRef(null);
  /* A função pode mudar a cada render; a referência evita recriar o desenho por isso. */
  const escolher = useRef(aoEscolher);
  escolher.current = aoEscolher;

  useEffect(() => {
    const cy = cytoscape({
      container: area.current,
      elements: elementos,
      style: ESTILO,
      layout: { name: 'preset' },
      minZoom: 0.3,
      maxZoom: 2.5,
      boxSelectionEnabled: false
    });
    cy.layout(LAYOUT).run();

    /* A área é larga: se o grafo saiu mais alto que largo, gira 90° para aproveitar a largura. */
    const caixa = cy.nodes().boundingBox();
    if (caixa.h > caixa.w) cy.nodes().positions((no) => ({ x: no.position('y'), y: -no.position('x') }));
    cy.fit(undefined, 24);

    cy.on('tap', 'node', (evento) => {
      destacarVizinhanca(cy, evento.target);
      escolher.current({ grupo: 'no', dados: evento.target.data() });
    });
    cy.on('tap', 'edge', (evento) => {
      limparDestaque(cy);
      escolher.current({ grupo: 'aresta', dados: evento.target.data() });
    });
    cy.on('tap', (evento) => {
      if (evento.target !== cy) return;
      limparDestaque(cy);
      escolher.current(null);
    });

    return () => cy.destroy();
  }, [elementos]);

  return (
    <div ref={area} className="grafo" role="img"
         aria-label="Desenho do grafo de conexões. A mesma rede está listada em texto abaixo." />
  );
}
