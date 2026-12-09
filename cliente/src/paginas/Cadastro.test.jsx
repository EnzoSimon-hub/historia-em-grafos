import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';

const SESSAO_DA_ANA = { usuario: 'ana', nome: 'Ana Lima', papel: 'NOVATO', token: 't', expiraEm: '2999-01-01T00:00:00Z' };

function api(cadastro) {
  return simularFetch({
    'GET /api/personagens': { corpo: [] },
    'GET /api/eventos': { corpo: [] },
    'GET /api/locais': { corpo: [] },
    'POST /api/usuarios': cadastro,
    'POST /api/sessao': { corpo: SESSAO_DA_ANA }
  });
}

async function preencher(usuario) {
  await usuario.type(screen.getByLabelText(/Login/), 'ana');
  await usuario.type(screen.getByLabelText(/Nome/), 'Ana Lima');
  await usuario.type(screen.getByLabelText(/Senha/), 'segredo123');
  await usuario.click(screen.getByRole('button', { name: 'Criar conta' }));
}

describe('Cadastro', () => {
  it('cria a conta, entra e mostra o nome com o papel', async () => {
    const falso = api({ status: 201, corpo: { login: 'ana', nome: 'Ana Lima', papel: 'NOVATO' } });
    const { usuario } = renderizarEm('/cadastro');
    await preencher(usuario);

    expect(await screen.findByText('Ana Lima (novato)')).toBeInTheDocument();
    const cadastro = falso.mock.calls.find(([url, op]) => url === '/api/usuarios' && op?.method === 'POST');
    expect(JSON.parse(cadastro[1].body)).toEqual({ login: 'ana', nome: 'Ana Lima', senha: 'segredo123' });
    const login = falso.mock.calls.find(([url]) => url === '/api/sessao');
    expect(JSON.parse(login[1].body)).toEqual({ usuario: 'ana', senha: 'segredo123' });
  });

  it('login repetido mostra o aviso junto do campo Login', async () => {
    api({ status: 409, corpo: problema(409, 'Conflito', 'Esse login já existe. Escolha outro.',
      { erros: [{ campo: 'login', mensagem: 'já está em uso' }] }) });
    const { usuario } = renderizarEm('/cadastro');
    await preencher(usuario);

    const campo = screen.getByLabelText(/Login/).closest('.campo');
    expect(await within(campo).findByText('Esse login já existe. Escolha outro.')).toBeInTheDocument();
    expect(screen.queryByText('Ana Lima (novato)')).not.toBeInTheDocument();
  });

  it('a janela de login leva ao cadastro', async () => {
    api({ status: 201, corpo: {} });
    const { usuario } = renderizarEm('/');
    await usuario.click(screen.getByRole('button', { name: 'Entrar' }));
    await usuario.click(within(screen.getByRole('dialog', { name: 'Entrar' })).getByRole('link', { name: 'Criar conta' }));
    expect(await screen.findByRole('heading', { name: 'Criar conta' })).toBeInTheDocument();
  });
});
