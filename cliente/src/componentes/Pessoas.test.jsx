import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { simularFetch } from '../testes/fetchFalso';
import { GRAFO_DE_TESTE } from '../testes/acervo';

const PESSOAS = [
  { login: 'curador', nome: 'Curador', papel: 'CURADOR', aprovadas: 0, recusadas: 0, pendentes: 0 },
  { login: 'ana', nome: 'Ana Lima', papel: 'NOVATO', aprovadas: 3, recusadas: 0, pendentes: 1 },
  { login: 'bia', nome: 'Bia Souza', papel: 'CONFIAVEL', aprovadas: 5, recusadas: 1, pendentes: 0 }
];

function api() {
  return simularFetch({
    'GET /api/grafo': { corpo: GRAFO_DE_TESTE },
    'GET /api/contribuicoes': { corpo: [] },
    'GET /api/usuarios': { corpo: PESSOAS },
    'PUT /api/usuarios/ana/papel': ({ corpo }) => ({ corpo: { ...PESSOAS[1], papel: corpo.papel } }),
    'PUT /api/usuarios/bia/papel': ({ corpo }) => ({ corpo: { ...PESSOAS[2], papel: corpo.papel } }),
    'POST /api/usuarios/bia/desfazer': {
      corpo: { desfeitos: 2, conflitos: [{ registro: 'REG-0003', alvo: 'PER-0002', motivo: 'alterado depois por outra pessoa' }] }
    }
  });
}

const linhaDe = (nome) => screen.getByRole('cell', { name: nome }).closest('tr');
const chamadas = (falso, metodo, fim) => falso.mock.calls.filter(([url, op]) => op?.method === metodo && url.endsWith(fim));

describe('Pessoas', () => {
  it('lista as contas com as contagens; tornar confiável envia o novo papel', async () => {
    const falso = api();
    const { usuario } = renderizarEm('/painel?aba=pessoas', { curador: true });
    await screen.findByRole('cell', { name: 'Ana Lima' });
    expect(within(linhaDe('Ana Lima')).getByText('novato')).toBeInTheDocument();
    expect(within(linhaDe('Curador')).queryByRole('button')).not.toBeInTheDocument();

    await usuario.click(within(linhaDe('Ana Lima')).getByRole('button', { name: 'Tornar confiável' }));
    expect(await screen.findByText('Ana Lima agora é confiável.')).toBeInTheDocument();
    expect(JSON.parse(chamadas(falso, 'PUT', '/ana/papel')[0][1].body)).toEqual({ papel: 'CONFIAVEL' });
  });

  it('rebaixar e desfazer tudo: confirma, rebaixa, desfaz e mostra o relatório', async () => {
    const falso = api();
    const { usuario } = renderizarEm('/painel?aba=pessoas', { curador: true });
    await screen.findByRole('cell', { name: 'Bia Souza' });
    await usuario.click(within(linhaDe('Bia Souza')).getByRole('button', { name: 'Rebaixar e desfazer tudo' }));

    const dialogo = screen.getByRole('dialog');
    expect(within(dialogo).getByText('Isso tira a confiança de Bia Souza e desfaz tudo o que essa pessoa publicou. Continuar?'))
      .toBeInTheDocument();
    await usuario.click(within(dialogo).getByRole('button', { name: 'Rebaixar e desfazer' }));

    expect(await screen.findByText('2 mudanças desfeitas')).toBeInTheDocument();
    expect(screen.getByText('PER-0002 — alterado depois por outra pessoa')).toBeInTheDocument();
    expect(JSON.parse(chamadas(falso, 'PUT', '/bia/papel')[0][1].body)).toEqual({ papel: 'NOVATO' });
    expect(chamadas(falso, 'POST', '/bia/desfazer')).toHaveLength(1);
  });
});
