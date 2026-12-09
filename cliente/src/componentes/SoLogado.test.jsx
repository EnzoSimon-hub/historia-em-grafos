import { screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { BOSWORTH, HENRIQUE } from '../testes/acervo';

const SESSAO_NOVA = { usuario: 'curador', nome: 'Curador', papel: 'CURADOR', token: 'token-novo', expiraEm: '2999-01-01T00:00:00Z' };
const RECUSA = { status: 401, corpo: problema(401, 'Não autenticado', 'Sua sessão expirou. Entre de novo.') };

function api(extras = {}) {
  return simularFetch({
    'GET /api/personagens': { corpo: [HENRIQUE] },
    [`GET /api/personagens/${HENRIQUE.id}`]: { corpo: HENRIQUE },
    'GET /api/relacoes': { corpo: [] },
    'GET /api/eventos': { corpo: [BOSWORTH] },
    [`GET /api/eventos/${BOSWORTH.id}`]: { corpo: BOSWORTH },
        'POST /api/sessao': { corpo: SESSAO_NOVA },
    ...extras
  });
}

const janela = () => screen.getByRole('dialog', { name: 'Entrar' });

async function entrarPelaJanela(usuario) {
  await usuario.type(within(janela()).getByLabelText(/Usuário/), 'curador');
  await usuario.type(within(janela()).getByLabelText(/Senha/), 'certa');
  await usuario.click(within(janela()).getByRole('button', { name: 'Entrar' }));
}

describe('SoLogado', () => {
  it('visitante numa rota de curador vê a janela de login, não o formulário', async () => {
    api();
    const { usuario } = renderizarEm('/personagens/novo');
    expect(within(janela()).getByText('Esta tela é para quem tem conta. Entre para continuar.')).toBeInTheDocument();
    expect(screen.queryByLabelText(/^Nome/)).not.toBeInTheDocument();
    await entrarPelaJanela(usuario);
    expect(await screen.findByLabelText(/^Nome/)).toBeInTheDocument();
  });

  it.each([
    ['/personagens', '+ Novo personagem'],
    ['/eventos', '+ Novo evento']
  ])('visitante em %s não vê o link de criar', async (caminho, rotulo) => {
    api();
    renderizarEm(caminho);
    await screen.findAllByRole('article');
    expect(screen.queryByRole('link', { name: rotulo })).not.toBeInTheDocument();
  });

  it.each([
    ['/personagens', '+ Novo personagem'],
    ['/eventos', '+ Novo evento']
  ])('curador em %s vê o link de criar', async (caminho, rotulo) => {
    api();
    renderizarEm(caminho, { curador: true });
    expect(await screen.findByRole('link', { name: rotulo })).toBeInTheDocument();
  });

  it.each([`/personagens/${HENRIQUE.id}`, `/eventos/${BOSWORTH.id}`])('visitante na ficha %s não vê Editar nem Excluir', async (caminho) => {
    api();
    renderizarEm(caminho);
    await screen.findByRole('heading', { level: 2 });
    expect(screen.queryByRole('link', { name: 'Editar' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Excluir' })).not.toBeInTheDocument();
  });

  it.each([`/personagens/${HENRIQUE.id}`, `/eventos/${BOSWORTH.id}`])('curador na ficha %s vê Editar e Excluir', async (caminho) => {
    api();
    renderizarEm(caminho, { curador: true });
    expect(await screen.findByRole('link', { name: 'Editar' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Excluir' })).toBeInTheDocument();
  });

  it('sessão vencida no meio da edição mantém o que foi digitado', async () => {
    let tentativas = 0;
    const falso = api({
      'POST /api/personagens': () => (++tentativas === 1
        ? RECUSA
        : { status: 201, corpo: { ...HENRIQUE, id: 'PER-0007', nome: 'Jaime I' } }),
      'GET /api/personagens/PER-0007': { corpo: { ...HENRIQUE, id: 'PER-0007', nome: 'Jaime I' } },
      'GET /api/relacoes': { corpo: [] }
    });
    const { usuario } = renderizarEm('/personagens/novo', { curador: true });
    await usuario.type(screen.getByLabelText(/^Nome/), 'Jaime I');
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));

    expect(await within(await screen.findByRole('dialog', { name: 'Entrar' }))
      .findByText('Sua sessão expirou. Entre de novo.')).toBeInTheDocument();
    expect(screen.getByLabelText(/^Nome/)).toHaveValue('Jaime I');

    await entrarPelaJanela(usuario);
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));
    expect(await screen.findByRole('heading', { level: 2, name: 'Jaime I' })).toBeInTheDocument();
    const posts = falso.mock.calls.filter(([url, op]) => url === '/api/personagens' && op?.method === 'POST');
    expect(posts[1][1].headers.Authorization).toBe('Bearer token-novo');
  });
});
