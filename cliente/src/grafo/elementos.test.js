import { describe, expect, it } from 'vitest';
import { CORES, paraElementos } from './elementos';
import { GRAFO_DE_TESTE } from '../testes/acervo';

const noDe = (elementos, id) => elementos.nos.find((n) => n.id === id);

describe('paraElementos', () => {
  it('personagem: caixa com a borda da cor da dinastia e rótulo com o período', () => {
    const henrique = noDe(paraElementos(GRAFO_DE_TESTE), 'PER-0001');
    expect(henrique).toMatchObject({ entidade: 'Personagem', nome: 'Henrique VII', shape: 'box', label: 'Henrique VII\n1457–1509' });
    expect(henrique.color.border).toBe('#c9a84c');
  });

  it('dinastia fora da paleta usa a cor neutra; ano ausente vira ?', () => {
    const grafo = {
      nos: [{ id: 'PER-0009', entidade: 'Personagem', nome: 'Henrique VI', atributos: { dinastia: 'Casa Lancaster', nascimento: 1421, morte: null } }],
      arestas: []
    };
    const [no] = paraElementos(grafo).nos;
    expect(no.color.border).toBe('#6b6580');
    expect(no.label).toBe('Henrique VI\n1421–?');
  });

  it('evento é um círculo laranja com o ano tirado da data em texto livre', () => {
    const bosworth = noDe(paraElementos(GRAFO_DE_TESTE), 'EVE-0001');
    expect(bosworth).toMatchObject({ shape: 'circle', label: 'Batalha de\nBosworth\n1485' });
    expect(bosworth.color.border).toBe('#cc7a33');
    expect(noDe(paraElementos(GRAFO_DE_TESTE), 'EVE-0002').label).toBe('Derrota da\nArmada\nEspanhola\n1588');
  });

  it('local é uma elipse verde e mostra o tipo', () => {
    const inglaterra = noDe(paraElementos(GRAFO_DE_TESTE), 'LOC-0001');
    expect(inglaterra).toMatchObject({ shape: 'ellipse', label: 'Inglaterra\nReino' });
    expect(inglaterra.color.border).toBe(CORES.Local);
  });

  it('arestas têm seta, o tipo como rótulo, a descrição e id formado pela tripla', () => {
    const { arestas } = paraElementos(GRAFO_DE_TESTE);
    expect(arestas).toHaveLength(7);
    expect(arestas[0]).toMatchObject({
      id: 'PER-0001|LUTOU_CONTRA|PER-0003', from: 'PER-0001', to: 'PER-0003',
      tipo: 'LUTOU_CONTRA', label: 'LUTOU_CONTRA', arrows: 'to', descricao: null
    });
    expect(arestas[1].title).toBe('Venceu e foi coroado.');
  });

  it('espécie oculta sai com as arestas que tocam nela', () => {
    const { nos, arestas } = paraElementos(GRAFO_DE_TESTE, ['Local']);
    expect(nos.some((n) => n.entidade === 'Local')).toBe(false);
    expect(arestas.map((a) => a.tipo)).toEqual(['LUTOU_CONTRA', 'PARTICIPOU_DA', 'PARTICIPOU_DA', 'PARTICIPOU_DA']);
  });

  it('aresta para um nó que não veio na resposta é ignorada', () => {
    const grafo = { ...GRAFO_DE_TESTE, arestas: [...GRAFO_DE_TESTE.arestas, { origem: 'PER-0001', tipo: 'PAI_DE', destino: 'PER-9999', descricao: null }] };
    expect(paraElementos(grafo).arestas).toHaveLength(7);
  });
});
