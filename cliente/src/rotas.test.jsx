import { screen } from '@testing-library/react';
import { beforeEach, describe, expect, it } from 'vitest';
import { renderizarEm } from './testes/renderizar';
import { simularFetch } from './testes/fetchFalso';

beforeEach(() => {
  simularFetch({
    'GET /api/personagens': { corpo: [] }, 'GET /api/eventos': { corpo: [] }, 'GET /api/grafo': { corpo: { nos: [], arestas: [] } },
    'GET /api/locais': { corpo: [] }
  });
});

describe('rotas', () => {
  it('/ mostra o início com o menu marcado', async () => {
    renderizarEm('/');
    const menu = screen.getByRole('navigation', { name: 'Navegação principal' });
    expect(await screen.findByRole('heading', { level: 2, name: 'O acervo como uma rede, não como uma lista' })).toBeInTheDocument();
    expect(menu.querySelector('[aria-current="page"]')).toHaveTextContent('Início');
  });

  it('rota desconhecida mostra Página não encontrada', () => {
    renderizarEm('/nao-existe');
    expect(screen.getByRole('heading', { name: 'Página não encontrada' })).toBeInTheDocument();
    expect(screen.getAllByRole('link', { name: 'Personagens' }).length).toBeGreaterThan(0);
  });

  it('o layout tem cabeçalho e rodapé do site', () => {
    renderizarEm('/eventos');
    expect(screen.getByRole('heading', { level: 1, name: 'História em Grafos' })).toBeInTheDocument();
    expect(screen.getByText('História em Grafos — interface em React (Etapa 08)')).toBeInTheDocument();
  });

  it.each([
    ['/grafo', 'Grafo de conexões'],
    ['/painel', 'Painel do Curador'],
    ['/locais', 'Locais']
  ])('%s responde com a tela certa', async (caminho, titulo) => {
    renderizarEm(caminho);
    expect(await screen.findByRole('heading', { level: 2, name: titulo })).toBeInTheDocument();
  });

  it('/relacoes/nova sem login abre a janela de login', () => {
    renderizarEm('/relacoes/nova');
    expect(screen.getByRole('dialog', { name: 'Entrar como curador' })).toBeInTheDocument();
  });
});
