/*
 * Grafo da API → nós e arestas da vis-network. Função pura (sem tela), por
 * isso testada sozinha. Decide a aparência de cada nó; desenho, física, zoom
 * e arraste ficam com a biblioteca (componentes/Grafo.jsx).
 *
 *   { nos: [{ id, entidade, nome, atributos }], arestas: [{ origem, tipo, destino, descricao, fonte, autor }] }
 *     → { nos: [{ id, label, shape, color, … }], arestas: [{ id, from, to, label, … }] }
 *
 * Formas da proposta (seção 7.3): personagem = caixa na cor da dinastia,
 * evento = círculo laranja, local = elipse verde.
 */

/* As cores do estilo.css: a vis-network desenha em <canvas> e não lê CSS. */
export const CORES = {
  'Casa Tudor': '#c9a84c',
  'Casa York': '#6a8acc',
  'Casa Plantageneta': '#8a6acc',
  'Casa Stuart': '#6aaa80',
  neutra: '#6b6580',
  Evento: '#cc7a33',
  Local: '#4a8a5c'
};

const FUNDO = '#16162a';
const FUNDO_DESTACADO = '#24243f';
const FORMA = { Personagem: 'box', Evento: 'circle', Local: 'ellipse' };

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

function montarNo(no) {
  const cor = corDoNo(no);
  const destaque = { background: FUNDO_DESTACADO, border: cor };
  return {
    id: no.id,
    entidade: no.entidade,
    nome: no.nome,
    label: linhasDoNo(no).join('\n'),
    shape: FORMA[no.entidade],
    color: { background: FUNDO, border: cor, highlight: destaque, hover: destaque },
    opacity: 1
  };
}

/** Nós e arestas da vis-network; `ocultas` são espécies tiradas pelo filtro (as arestas delas saem junto). */
export function paraElementos(grafo, ocultas = []) {
  const nos = grafo.nos.filter((no) => !ocultas.includes(no.entidade));
  const visiveis = new Set(nos.map((no) => no.id));
  /* Só entram as arestas com as duas pontas na tela: uma aresta solta não tem onde ser desenhada. */
  const arestas = grafo.arestas.filter((a) => visiveis.has(a.origem) && visiveis.has(a.destino));
  return {
    nos: nos.map(montarNo),
    arestas: arestas.map(({ origem, tipo, destino, descricao, fonte = null, autor = null }) => {
      /* Dica ao passar o mouse: a descrição e, embaixo, de onde veio a informação. */
      const dica = [descricao, fonte && `Fonte: ${fonte}`].filter(Boolean).join('\n');
      return {
        id: `${origem}|${tipo}|${destino}`,
        from: origem,
        to: destino,
        tipo,
        descricao,
        fonte,
        autor,
        label: tipo,
        arrows: 'to',
        color: { opacity: 1 },
        ...(dica ? { title: dica } : {})
      };
    })
  };
}
