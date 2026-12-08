import { screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { simularFetch } from '../testes/fetchFalso';
import { ELIZABETH, HENRIQUE } from '../testes/acervo';

describe('ListaPersonagens', () => {
  it('mostra Carregando e depois os cartões vindos da API', async () => {
    simularFetch({ 'GET /api/personagens': { corpo: [ELIZABETH, HENRIQUE] } });
    renderizarEm('/personagens', { curador: true });
    expect(screen.getByText('Carregando personagens…')).toBeInTheDocument();
    const cartao = (await screen.findByRole('link', { name: 'Henrique VII' })).closest('article');
    expect(screen.getByRole('link', { name: 'Elizabeth I' })).toHaveAttribute('href', '/personagens/PER-0002');
    expect(within(cartao).getByText('Casa Tudor')).toBeInTheDocument();
    expect(within(cartao).getByText('1457')).toBeInTheDocument();
    expect(screen.queryByText('Carregando personagens…')).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: '+ Novo personagem' })).toHaveAttribute('href', '/personagens/novo');
  });

  it('buscar consulta a API com ?nome= e atualiza a lista', async () => {
    const fetchFalso = simularFetch({
      'GET /api/personagens': (requisicao) => ({
        corpo: requisicao.busca.get('nome') === 'Eliz' ? [ELIZABETH] : [ELIZABETH, HENRIQUE]
      })
    });
    const { usuario } = renderizarEm('/personagens', { curador: true });
    await screen.findByRole('link', { name: 'Henrique VII' });
    await usuario.type(screen.getByRole('searchbox', { name: 'Buscar por nome' }), 'Eliz');
    await usuario.click(screen.getByRole('button', { name: 'Buscar' }));
    expect(await screen.findByText('Personagens com “Eliz” no nome')).toBeInTheDocument();
    await waitFor(() => expect(fetchFalso).toHaveBeenLastCalledWith('/api/personagens?nome=Eliz', expect.anything()));
    await waitFor(() => expect(screen.queryByRole('link', { name: 'Henrique VII' })).not.toBeInTheDocument());
    expect(await screen.findByRole('link', { name: 'Elizabeth I' })).toBeInTheDocument();
  });

  it('lista vazia com busca oferece Mostrar todos', async () => {
    simularFetch({
      'GET /api/personagens': (requisicao) => ({ corpo: requisicao.busca.get('nome') ? [] : [HENRIQUE] })
    });
    const { usuario } = renderizarEm('/personagens?nome=Zzz', { curador: true });
    expect(await screen.findByText('Nenhum personagem encontrado.')).toBeInTheDocument();
    await usuario.click(screen.getByRole('button', { name: 'Mostrar todos' }));
    expect(await screen.findByRole('link', { name: 'Henrique VII' })).toBeInTheDocument();
    expect(screen.getByRole('searchbox')).toHaveValue('');
  });

  it('API inacessível mostra o erro e Tentar de novo recarrega', async () => {
    let chamadas = 0;
    simularFetch({
      'GET /api/personagens': () => (++chamadas === 1 ? { status: 502, texto: '' } : { corpo: [HENRIQUE] })
    });
    const { usuario } = renderizarEm('/personagens', { curador: true });
    const alerta = await screen.findByRole('alert');
    expect(alerta).toHaveTextContent('Não foi possível falar com a API');
    await usuario.click(within(alerta).getByRole('button', { name: 'Tentar de novo' }));
    expect(await screen.findByRole('link', { name: 'Henrique VII' })).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });
});