import { describe, expect, it } from 'vitest';
import { CORES, paraElementos } from './elementos';
import { GRAFO_DE_TESTE } from '../testes/acervo';

const nos = (elementos) => elementos.filter((e) => e.group === 'nodes');
const arestas = (elementos) => elementos.filter((e) => e.group === 'edges');
const noDe = (elementos, id) => nos(elementos).find((n) => n.data.id === id);

describe('paraElementos', () => {
  it('personagem: cor da dinastia e rótulo com o período', () => {
    const henrique = noDe(paraElementos(GRAFO_DE_TESTE), 'PER-0001');
    expect(henrique.data).toMatchObject({ entidade: 'Personagem', nome: 'Henrique VII', cor: '#c9a84c', rotulo: 'Henrique VII\n1457–1509' });
    expect(henrique.position).toEqual({ x: expect.any(Number), y: expect.any(Number) });
  });

  it('dinastia fora da paleta usa a cor neutra; ano ausente vira ?', () => {
    const grafo = {
      nos: [{ id: 'PER-0009', entidade: 'Personagem', nome: 'Henrique VI', atributos: { dinastia: 'Casa Lancaster', nascimento: 1421, morte: null } }],
      arestas: []
    };
    const [no] = paraElementos(grafo);
    expect(no.data.cor).toBe('#6b6580');
    expect(no.data.rotulo).toBe('Henrique VI\n1421–?');
  });

  it('evento é um círculo laranja com o ano tirado da data em texto livre', () => {
    const bosworth = noDe(paraElementos(GRAFO_DE_TESTE), 'EVE-0001');
    expect(bosworth.data.cor).toBe('#cc7a33');
    expect(bosworth.data.largura).toBe(bosworth.data.altura);
    expect(bosworth.data.rotulo).toBe('Batalha de\nBosworth\n1485');
    expect(noDe(paraElementos(GRAFO_DE_TESTE), 'EVE-0002').data.rotulo).toBe('Derrota da\nArmada\nEspanhola\n1588');
  });

  it('local é verde e mostra o tipo', () => {
    const inglaterra = noDe(paraElementos(GRAFO_DE_TESTE), 'LOC-0001');
    expect(inglaterra.data).toMatchObject({ cor: '#4a8a5c', rotulo: 'Inglaterra\nReino' });
    expect(CORES.Local).toBe('#4a8a5c');
  });

  it('arestas levam tipo e descrição, com id formado pela tripla', () => {
    const [primeira] = arestas(paraElementos(GRAFO_DE_TESTE));
    expect(primeira.data).toEqual({
      id: 'PER-0001|LUTOU_CONTRA|PER-0003', source: 'PER-0001', target: 'PER-0003', tipo: 'LUTOU_CONTRA', descricao: null
    });
    expect(arestas(paraElementos(GRAFO_DE_TESTE))).toHaveLength(7);
  });

  it('espécie oculta sai com as arestas que tocam nela', () => {
    const elementos = paraElementos(GRAFO_DE_TESTE, ['Local']);
    expect(nos(elementos).some((n) => n.data.entidade === 'Local')).toBe(false);
    expect(arestas(elementos).map((a) => a.data.tipo)).toEqual(['LUTOU_CONTRA', 'PARTICIPOU_DA', 'PARTICIPOU_DA', 'PARTICIPOU_DA']);
  });

  it('aresta para um nó que não veio na resposta é ignorada', () => {
    const grafo = { ...GRAFO_DE_TESTE, arestas: [...GRAFO_DE_TESTE.arestas, { origem: 'PER-0001', tipo: 'PAI_DE', destino: 'PER-9999', descricao: null }] };
    expect(arestas(paraElementos(grafo))).toHaveLength(7);
  });
});
