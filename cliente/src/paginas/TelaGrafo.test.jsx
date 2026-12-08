import { act, screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { simularFetch } from '../testes/fetchFalso';
import { GRAFO_DE_TESTE } from '../testes/acervo';
import { instancias, ultimaInstancia } from '../testes/cytoscapeFalso';

const idsDosNos = (cy) => cy.opcoes.elements.filter((e) => e.group === 'nodes').map((e) => e.data.id);
const detalhes = () => screen.getByRole('complementary', { name: 'Detalhes' });

async function abrir(caminho = '/grafo') {
  const tela = renderizarEm(caminho);
  await screen.findByText(/Relações em texto/);
  /* O desenho é criado num useEffect, depois da tela aparecer. */
  await waitFor(() => expect(instancias.length).toBeGreaterThan(0));
  return tela;
}

describe('TelaGrafo', () => {
  it('carrega o grafo da API, entrega os elementos ao Cytoscape e lista as relações em texto', async () => {
    simularFetch({ 'GET /api/grafo': { corpo: GRAFO_DE_TESTE } });
    renderizarEm('/grafo');
    expect(screen.getByText('Carregando grafo…')).toBeInTheDocument();
    expect(await screen.findByText('Relações em texto (7)')).toBeInTheDocument();
    await waitFor(() => expect(ultimaInstancia()?.opcoes.elements).toHaveLength(14));
    expect(screen.getByText('Henrique VII LUTOU_CONTRA → Ricardo III')).toBeInTheDocument();
    expect(screen.getByText('Clique num nó ou numa aresta para ver os detalhes.')).toBeInTheDocument();
  });

  it('desmarcar Locais redesenha sem locais e a escolha fica na URL', async () => {
    simularFetch({ 'GET /api/grafo': { corpo: GRAFO_DE_TESTE } });
    const { usuario } = await abrir();
    const primeiro = ultimaInstancia();
    await usuario.click(screen.getByRole('checkbox', { name: 'Locais' }));
    expect(primeiro.destruida).toBe(true);
    expect(idsDosNos(ultimaInstancia()).some((id) => id.startsWith('LOC'))).toBe(false);
    expect(screen.getByText('Relações em texto (4)')).toBeInTheDocument();
  });

  it('?ocultar=Local,Evento abre com as duas caixas desmarcadas', async () => {
    simularFetch({ 'GET /api/grafo': { corpo: GRAFO_DE_TESTE } });
    await abrir('/grafo?ocultar=Local,Evento');
    expect(screen.getByRole('checkbox', { name: 'Locais' })).not.toBeChecked();
    expect(screen.getByRole('checkbox', { name: 'Eventos' })).not.toBeChecked();
    expect(screen.getByRole('checkbox', { name: 'Personagens' })).toBeChecked();
    expect(idsDosNos(ultimaInstancia())).toEqual(['PER-0002', 'PER-0001', 'PER-0003']);
  });

  it('tocar num nó mostra o resumo com link para a ficha; tocar no fundo limpa', async () => {
    simularFetch({ 'GET /api/grafo': { corpo: GRAFO_DE_TESTE } });
    await abrir();
    act(() => ultimaInstancia().tocarNo({ id: 'PER-0001' }));
    expect(within(detalhes()).getByRole('heading', { name: 'Henrique VII' })).toBeInTheDocument();
    expect(within(detalhes()).getByText('Casa Tudor')).toBeInTheDocument();
    expect(within(detalhes()).getByRole('link', { name: 'Abrir ficha' })).toHaveAttribute('href', '/personagens/PER-0001');
    act(() => ultimaInstancia().tocarFundo());
    expect(within(detalhes()).getByText('Clique num nó ou numa aresta para ver os detalhes.')).toBeInTheDocument();
  });

  it('tocar numa aresta mostra tipo, pontas e descrição', async () => {
    simularFetch({ 'GET /api/grafo': { corpo: GRAFO_DE_TESTE } });
    await abrir();
    act(() => ultimaInstancia().tocarAresta({ id: 'PER-0001|LUTOU_CONTRA|PER-0003', source: 'PER-0001', target: 'PER-0003', tipo: 'LUTOU_CONTRA', descricao: null }));
    expect(within(detalhes()).getByText('Henrique VII LUTOU_CONTRA → Ricardo III')).toBeInTheDocument();
    expect(within(detalhes()).getByText('Sem descrição.')).toBeInTheDocument();
  });

  it('sair da página destrói o desenho', async () => {
    simularFetch({ 'GET /api/grafo': { corpo: GRAFO_DE_TESTE } });
    const { unmount } = await abrir();
    unmount();
    expect(ultimaInstancia().destruida).toBe(true);
  });

  it('API desligada mostra a mensagem e Tentar de novo refaz a consulta', async () => {
    let ligada = false;
    simularFetch({ 'GET /api/grafo': () => (ligada ? { corpo: GRAFO_DE_TESTE } : { status: 500, texto: '' }) });
    const { usuario } = renderizarEm('/grafo');
    expect(await screen.findByText(/Não foi possível falar com a API/)).toBeInTheDocument();
    expect(instancias).toHaveLength(0);
    ligada = true;
    await usuario.click(screen.getByRole('button', { name: 'Tentar de novo' }));
    expect(await screen.findByText('Relações em texto (7)')).toBeInTheDocument();
  });

  it('acervo vazio avisa em vez de desenhar', async () => {
    simularFetch({ 'GET /api/grafo': { corpo: { nos: [], arestas: [] } } });
    renderizarEm('/grafo');
    expect(await screen.findByText('O acervo está vazio.')).toBeInTheDocument();
    expect(instancias).toHaveLength(0);
  });
});
