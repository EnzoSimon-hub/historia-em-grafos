import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { simularFetch } from '../testes/fetchFalso';
import { GRAFO_DE_TESTE } from '../testes/acervo';

const numero = (regiao, rotulo) => within(regiao).getByText(rotulo).nextElementSibling;

describe('Inicio', () => {
  it('apresenta o projeto, os números do acervo e os atalhos', async () => {
    simularFetch({ 'GET /api/grafo': { corpo: GRAFO_DE_TESTE } });
    renderizarEm('/');
    expect(screen.getByRole('heading', { level: 2, name: 'O acervo como uma rede, não como uma lista' })).toBeInTheDocument();
    expect(screen.getByText('Carregando números do acervo…')).toBeInTheDocument();
    const numeros = await screen.findByRole('region', { name: 'Acervo em números' });
    expect(await within(numeros).findByText('Personagens')).toBeInTheDocument();
    expect(numero(numeros, 'Personagens')).toHaveTextContent('3');
    expect(numero(numeros, 'Eventos')).toHaveTextContent('2');
    expect(numero(numeros, 'Locais')).toHaveTextContent('2');
    expect(numero(numeros, 'Relações')).toHaveTextContent('7');
    expect(screen.getByRole('link', { name: 'Grafo de Conexões' })).toHaveAttribute('href', '/grafo');
    expect(screen.getByRole('link', { name: 'Listagem de Personagens' })).toHaveAttribute('href', '/personagens');
    expect(screen.getByRole('link', { name: 'Painel do Curador' })).toHaveAttribute('href', '/painel');
  });

  it('API desligada mostra a mensagem e Tentar de novo refaz a consulta', async () => {
    let ligada = false;
    simularFetch({ 'GET /api/grafo': () => (ligada ? { corpo: GRAFO_DE_TESTE } : { status: 500, texto: '' }) });
    const { usuario } = renderizarEm('/');
    expect(await screen.findByText(/Não foi possível falar com a API/)).toBeInTheDocument();
    ligada = true;
    await usuario.click(screen.getByRole('button', { name: 'Tentar de novo' }));
    const numeros = await screen.findByRole('region', { name: 'Acervo em números' });
    expect(await within(numeros).findByText('7')).toBeInTheDocument();
  });
});
