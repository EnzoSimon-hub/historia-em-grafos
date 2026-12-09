import { describe, expect, it } from 'vitest';
import { agruparConexoes } from './conexoes';

const HENRIQUE_VII = { id: 'PER-0001', nome: 'Henrique VII', entidade: 'Personagem' };
const HENRIQUE_VIII = { id: 'PER-0002', nome: 'Henrique VIII', entidade: 'Personagem' };
const RICARDO = { id: 'PER-0003', nome: 'Ricardo III', entidade: 'Personagem' };
const ARTUR = { id: 'PER-0004', nome: 'Artur Tudor', entidade: 'Personagem' };
const BOSWORTH = { id: 'EVE-0001', nome: 'Batalha de Bosworth', entidade: 'Evento' };

const rel = (origem, tipo, destino, descricao = null) => ({ origem, tipo, destino, descricao });

describe('agruparConexoes', () => {
  it('na ficha da origem a relação sai (→); na do destino ela chega (←)', () => {
    const relacoes = [rel(HENRIQUE_VII, 'PAI_DE', HENRIQUE_VIII)];
    expect(agruparConexoes('PER-0001', relacoes)).toEqual([{
      chave: 'PAI_DE:saida', tipo: 'PAI_DE', direcao: 'saida', rotulo: 'PAI_DE →',
      itens: [{ vizinho: HENRIQUE_VIII, descricao: null, fonte: null, autor: null, relacao: { origem: 'PER-0001', tipo: 'PAI_DE', destino: 'PER-0002' } }]
    }]);
    const [grupo] = agruparConexoes('PER-0002', relacoes);
    expect(grupo.rotulo).toBe('PAI_DE ←');
    expect(grupo.itens[0].vizinho).toEqual(HENRIQUE_VII);
  });

  it('participação é um grupo como os outros', () => {
    const [grupo] = agruparConexoes('PER-0001', [rel(HENRIQUE_VII, 'PARTICIPOU_DA', BOSWORTH, 'Venceu.')]);
    expect(grupo).toMatchObject({ rotulo: 'PARTICIPOU_DA →', itens: [{ vizinho: BOSWORTH, descricao: 'Venceu.' }] });
  });

  it('grupos em ordem alfabética de tipo, saída antes de entrada; itens por nome', () => {
    const relacoes = [
      rel(HENRIQUE_VII, 'PARTICIPOU_DA', BOSWORTH),
      rel(HENRIQUE_VII, 'PAI_DE', HENRIQUE_VIII),
      rel(HENRIQUE_VII, 'PAI_DE', ARTUR),
      rel(RICARDO, 'LUTOU_CONTRA', HENRIQUE_VII),
      rel(HENRIQUE_VII, 'LUTOU_CONTRA', RICARDO)
    ];
    const grupos = agruparConexoes('PER-0001', relacoes);
    expect(grupos.map((g) => g.rotulo)).toEqual(['LUTOU_CONTRA →', 'LUTOU_CONTRA ←', 'PAI_DE →', 'PARTICIPOU_DA →']);
    expect(grupos[2].itens.map((i) => i.vizinho.nome)).toEqual(['Artur Tudor', 'Henrique VIII']);
  });

  it('sem relações, nenhum grupo', () => {
    expect(agruparConexoes('PER-0001', [])).toEqual([]);
  });
});
