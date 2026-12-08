/*
 * Grafo da API → elementos do Cytoscape. Função pura (sem tela), por isso
 * testada sozinha. Decide a aparência de cada nó; desenho, zoom, arraste e
 * posições finais ficam com a biblioteca (componentes/Grafo.jsx).
 *
 *   { nos: [{ id, entidade, nome, atributos }], arestas: [{ origem, tipo, destino, descricao }] }
 *     → [{ group: 'nodes', data, position }, …, { group: 'edges', data }, …]
 *
 * Mesmas regras do grafo das Etapas 02–05 (web/assets/js/grafo.js).
 */

/* As cores do estilo.css: o Cytoscape desenha em <canvas> e não lê CSS. */
export const CORES = {
  'Casa Tudor': '#c9a84c',
  'Casa York': '#6a8acc',
  'Casa Plantageneta': '#8a6acc',
  'Casa Stuart': '#6aaa80',
  neutra: '#6b6580',
  Evento: '#cc7a33',
  Local: '#4a8a5c'
};

/* Tamanho aproximado do texto: a forma do nó é calculada para caber o rótulo. */
const LARGURA_DO_CARACTERE = 7;
const ALTURA_DA_LINHA = 16;

/* "Maria, Rainha dos Escoceses" → ["Maria, Rainha dos", "Escoceses"]: linhas de até `limite`, sem cortar palavras. */
function quebrarLinhas(texto, limite) {
  return texto.split(' ').reduce((linhas, palavra) => {
    const ultima = linhas.at(-1);
    if (ultima !== undefined && `${ultima} ${palavra}`.length <= limite) linhas[linhas.length - 1] = `${ultima} ${palavra}`;
    else linhas.push(palavra);
    return linhas;
  }, []);
}

/* "22 de agosto de 1485" → "1485": a data é texto livre; fica o primeiro número de 3 ou 4 dígitos. */
function anoDaData(data) {
  return data?.match(/\d{3,4}/)?.[0] ?? null;
}

function linhasDoNo({ entidade, nome, atributos = {} }) {
  if (entidade === 'Personagem') {
    const { nascimento, morte } = atributos;
    const periodo = nascimento == null && morte == null ? [] : [`${nascimento ?? '?'}–${morte ?? '?'}`];
    return [...quebrarLinhas(nome, 18), ...periodo];
  }
  if (entidade === 'Evento') {
    const ano = anoDaData(atributos.data);
    return [...quebrarLinhas(nome, 12), ...(ano ? [ano] : [])];
  }
  return [...quebrarLinhas(nome, 14), ...(atributos.tipo ? [atributos.tipo] : [])];
}

function corDoNo({ entidade, atributos = {} }) {
  if (entidade === 'Personagem') return CORES[atributos.dinastia] ?? CORES.neutra;
  return CORES[entidade];
}

/* Posição inicial numa elipse, na ordem da API (personagens, eventos, locais): o layout parte daqui. */
function posicaoInicial(i, total) {
  const angulo = -Math.PI / 2 + i * ((2 * Math.PI) / total);
  return { x: 400 * Math.cos(angulo), y: 260 * Math.sin(angulo) };
}

function montarNo(no, i, total) {
  const linhas = linhasDoNo(no);
  const maisLonga = Math.max(...linhas.map((linha) => linha.length));
  let largura = maisLonga * LARGURA_DO_CARACTERE + 24;
  let altura = linhas.length * ALTURA_DA_LINHA + 14;
  if (no.entidade === 'Evento') largura = altura = Math.max(largura, altura) + 10; // círculo: diâmetro único
  else if (no.entidade === 'Local') largura += 20; // a elipse perde espaço nas pontas

  return {
    group: 'nodes',
    data: { id: no.id, entidade: no.entidade, nome: no.nome, rotulo: linhas.join('\n'), cor: corDoNo(no), largura, altura },
    position: posicaoInicial(i, total)
  };
}

/** Elementos do Cytoscape; `ocultas` são espécies tiradas pelo filtro (as arestas delas saem junto). */
export function paraElementos(grafo, ocultas = []) {
  const nos = grafo.nos.filter((no) => !ocultas.includes(no.entidade));
  const visiveis = new Set(nos.map((no) => no.id));
  /* O Cytoscape quebra com aresta para nó inexistente: só entram as que têm as duas pontas na tela. */
  const arestas = grafo.arestas.filter((a) => visiveis.has(a.origem) && visiveis.has(a.destino));
  return [
    ...nos.map((no, i) => montarNo(no, i, nos.length)),
    ...arestas.map(({ origem, tipo, destino, descricao }) => ({
      group: 'edges',
      data: { id: `${origem}|${tipo}|${destino}`, source: origem, target: destino, tipo, descricao }
    }))
  ];
}
