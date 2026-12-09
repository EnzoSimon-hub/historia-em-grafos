import { screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { BOSWORTH, HENRIQUE, INGLATERRA, RICARDO } from '../testes/acervo';

const ponta = (entidade, { id, nome }) => ({ id, nome, entidade });
const P_HENRIQUE = ponta('Personagem', HENRIQUE);
const P_RICARDO = ponta('Personagem', RICARDO);
const P_EDMUNDO = { id: 'PER-0009', nome: 'Edmundo Tudor', entidade: 'Personagem' };

function api({ remover } = {}) {
  let relacoes = [
    { origem: P_HENRIQUE, tipo: 'LUTOU_CONTRA', destino: P_RICARDO, descricao: null },
    { origem: P_HENRIQUE, tipo: 'PARTICIPOU_DA', destino: ponta('Evento', BOSWORTH), descricao: 'Venceu e foi coroado.' },
    { origem: P_HENRIQUE, tipo: 'GOVERNOU', destino: ponta('Local', INGLATERRA), descricao: null },
    { origem: P_EDMUNDO, tipo: 'PAI_DE', destino: P_HENRIQUE, descricao: null }
  ];
  return simularFetch({
    [`GET /api/personagens/${HENRIQUE.id}`]: { corpo: HENRIQUE },
    'GET /api/relacoes': ({ busca }) => (busca.get('entidade') === HENRIQUE.id ? { corpo: relacoes } : { corpo: [] }),
    'DELETE /api/relacoes': remover ?? (({ busca }) => {
      relacoes = relacoes.filter((r) => !(r.origem.id === busca.get('origem') && r.tipo === busca.get('tipo')
        && r.destino.id === busca.get('destino')));
      return { status: 204 };
    })
  });
}

const secao = () => screen.getByRole('region', { name: 'Conexões' });

describe('Conexoes', () => {
  it('visitante vê as conexões agrupadas, com direção e link para cada vizinho', async () => {
    api();
    renderizarEm(`/personagens/${HENRIQUE.id}`);
    expect(await within(await screen.findByRole('region', { name: 'Conexões' }))
      .findByRole('link', { name: 'Ricardo III' })).toHaveAttribute('href', '/personagens/PER-0003');
    expect(within(secao()).getByText('LUTOU_CONTRA →')).toBeInTheDocument();
    expect(within(secao()).getByText('PAI_DE ←')).toBeInTheDocument();
    expect(within(secao()).getByRole('link', { name: 'Batalha de Bosworth' })).toHaveAttribute('href', '/eventos/EVE-0001');
    expect(within(secao()).getByRole('link', { name: 'Inglaterra' })).toHaveAttribute('href', '/locais/LOC-0001');
    expect(within(secao()).getByText('Venceu e foi coroado.')).toBeInTheDocument();
    expect(within(secao()).queryByRole('button', { name: /Remover/ })).not.toBeInTheDocument();
    expect(within(secao()).queryByRole('link', { name: 'Criar relação' })).not.toBeInTheDocument();
  });

  it('curador vê Criar relação com a origem já escolhida', async () => {
    api();
    renderizarEm(`/personagens/${HENRIQUE.id}`, { curador: true });
    expect(await screen.findByRole('link', { name: 'Criar relação' })).toHaveAttribute('href', '/relacoes/nova?origem=PER-0001');
  });

  it('curador remove uma conexão: DELETE com origem, tipo e destino, e a seção recarrega', async () => {
    const falso = api();
    const { usuario } = renderizarEm(`/personagens/${HENRIQUE.id}`, { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Remover LUTOU_CONTRA → Ricardo III' }));
    await waitFor(() => expect(within(secao()).queryByRole('link', { name: 'Ricardo III' })).not.toBeInTheDocument());
    expect(screen.getByText('Relação removida.')).toBeInTheDocument();
    const [url] = falso.mock.calls.find(([, op]) => op?.method === 'DELETE');
    expect(url).toBe('/api/relacoes?origem=PER-0001&tipo=LUTOU_CONTRA&destino=PER-0003');
  });

  it('remover uma conexão que chega usa a origem de verdade (o vizinho)', async () => {
    const falso = api();
    const { usuario } = renderizarEm(`/personagens/${HENRIQUE.id}`, { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Remover PAI_DE ← Edmundo Tudor' }));
    await waitFor(() => expect(falso.mock.calls.some(([, op]) => op?.method === 'DELETE')).toBe(true));
    const [url] = falso.mock.calls.find(([, op]) => op?.method === 'DELETE');
    expect(url).toBe('/api/relacoes?origem=PER-0009&tipo=PAI_DE&destino=PER-0001');
  });

  it('erro da API ao remover aparece na seção', async () => {
    api({ remover: { status: 404, corpo: problema(404, 'Recurso não encontrado', 'Não existe a relação PER-0001 -[LUTOU_CONTRA]-> PER-0003.') } });
    const { usuario } = renderizarEm(`/personagens/${HENRIQUE.id}`, { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Remover LUTOU_CONTRA → Ricardo III' }));
    expect(await within(secao()).findByText('Não existe a relação PER-0001 -[LUTOU_CONTRA]-> PER-0003.')).toBeInTheDocument();
  });

  it('falha só nas conexões: a seção mostra o erro com Tentar de novo e os atributos continuam', async () => {
    let tentativas = 0;
    simularFetch({
      [`GET /api/personagens/${HENRIQUE.id}`]: { corpo: HENRIQUE },
      'GET /api/relacoes': () => (++tentativas === 1
        ? { status: 503, corpo: problema(503, 'Banco indisponível', 'O banco de dados não respondeu.') }
        : { corpo: [] })
    });
    const { usuario } = renderizarEm(`/personagens/${HENRIQUE.id}`);
    expect(await within(await screen.findByRole('region', { name: 'Conexões' }))
      .findByText('O banco de dados não respondeu.')).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 2, name: 'Henrique VII' })).toBeInTheDocument();
    expect(screen.getByText('Casa Tudor', { selector: 'dd' })).toBeInTheDocument();
    await usuario.click(within(secao()).getByRole('button', { name: 'Tentar de novo' }));
    expect(await within(secao()).findByText('Nenhuma conexão registrada.')).toBeInTheDocument();
  });

  it('sem conexões mostra o aviso', async () => {
    simularFetch({ [`GET /api/personagens/${HENRIQUE.id}`]: { corpo: HENRIQUE }, 'GET /api/relacoes': { corpo: [] } });
    renderizarEm(`/personagens/${HENRIQUE.id}`);
    expect(await screen.findByText('Nenhuma conexão registrada.')).toBeInTheDocument();
  });
});

describe('Conexões — fonte e autor', () => {
  it('mostra a fonte e quem registrou; sem fonte, "Fonte não informada"', async () => {
    simularFetch({
      [`GET /api/personagens/${HENRIQUE.id}`]: { corpo: HENRIQUE },
      'GET /api/relacoes': { corpo: [
        { origem: P_HENRIQUE, tipo: 'LUTOU_CONTRA', destino: P_RICARDO, descricao: null, fonte: 'Ives 2004', autor: 'ana' },
        { origem: P_EDMUNDO, tipo: 'PAI_DE', destino: P_HENRIQUE, descricao: null, fonte: null, autor: null }
      ] }
    });
    renderizarEm(`/personagens/${HENRIQUE.id}`);
    const lutou = (await within(await screen.findByRole('region', { name: 'Conexões' })).findByRole('link', { name: 'Ricardo III' })).closest('li');
    expect(within(lutou).getByText('Fonte: Ives 2004 · por ana')).toBeInTheDocument();
    const pai = screen.getByRole('link', { name: 'Edmundo Tudor' }).closest('li');
    expect(within(pai).getByText('Fonte não informada')).toBeInTheDocument();
  });
});
