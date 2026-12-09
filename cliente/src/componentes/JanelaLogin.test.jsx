import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { HENRIQUE } from '../testes/acervo';
import { CHAVE_DA_SESSAO } from '../contexto/Sessao';

const SESSAO = { usuario: 'curador', nome: 'Curador', papel: 'CURADOR', token: 'token-novo', expiraEm: '2999-01-01T00:00:00Z' };

function api(extras = {}) {
  return simularFetch({
    'GET /api/personagens': { corpo: [HENRIQUE] },
    'POST /api/sessao': ({ corpo }) => (corpo.senha === 'certa'
      ? { corpo: SESSAO }
      : { status: 401, corpo: problema(401, 'Não autenticado', 'Usuário ou senha incorretos.') }),
    ...extras
  });
}

const dialogo = () => screen.getByRole('dialog', { name: 'Entrar' });
const posts = (falso) => falso.mock.calls.filter(([url, op]) => url.endsWith('/sessao') && op?.method === 'POST');

async function abrirEPreencher(usuario, nome, senha) {
  await usuario.click(screen.getByRole('button', { name: 'Entrar' }));
  if (nome) await usuario.type(within(dialogo()).getByLabelText(/Usuário/), nome);
  if (senha) await usuario.type(within(dialogo()).getByLabelText(/Senha/), senha);
  await usuario.click(within(dialogo()).getByRole('button', { name: 'Entrar' }));
}

describe('JanelaLogin', () => {
  it('visitante vê Entrar no cabeçalho e o menu completo', async () => {
    api();
    renderizarEm('/personagens');
    const menu = screen.getByRole('navigation', { name: 'Navegação principal' });
    for (const item of ['Início', 'Grafo', 'Personagens', 'Eventos', 'Locais', 'Painel']) {
      expect(within(menu).getByRole('link', { name: item })).toBeInTheDocument();
    }
    expect(screen.getByRole('button', { name: 'Entrar' })).toBeInTheDocument();
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('enviar vazio mostra os campos obrigatórios e não chama a API', async () => {
    const falso = api();
    const { usuario } = renderizarEm('/personagens');
    await abrirEPreencher(usuario);
    expect(within(dialogo()).getAllByText('é obrigatório')).toHaveLength(2);
    expect(posts(falso)).toHaveLength(0);
  });

  it('senha errada mostra a mensagem da API e mantém a janela', async () => {
    api();
    const { usuario } = renderizarEm('/personagens');
    await abrirEPreencher(usuario, 'curador', 'errada');
    expect(await within(dialogo()).findByText('Usuário ou senha incorretos.')).toBeInTheDocument();
    expect(localStorage.getItem(CHAVE_DA_SESSAO)).toBeNull();
  });

  it('login certo fecha a janela, mostra o curador e guarda a sessão; Sair desfaz', async () => {
    const falso = api();
    const { usuario } = renderizarEm('/personagens');
    await abrirEPreencher(usuario, 'curador', 'certa');
    expect(await screen.findByText('Curador (curador)')).toBeInTheDocument();
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(screen.getByText('Sessão iniciada como curador.')).toBeInTheDocument();
    expect(JSON.parse(localStorage.getItem(CHAVE_DA_SESSAO))).toEqual(SESSAO);
    expect(posts(falso)[0][1].body).toBe(JSON.stringify({ usuario: 'curador', senha: 'certa' }));

    await usuario.click(screen.getByRole('button', { name: 'Sair' }));
    expect(screen.getByRole('button', { name: 'Entrar' })).toBeInTheDocument();
    expect(screen.getByText('Sessão encerrada.')).toBeInTheDocument();
    expect(localStorage.getItem(CHAVE_DA_SESSAO)).toBeNull();
  });

  it('Cancelar fecha a janela sem entrar', async () => {
    api();
    const { usuario } = renderizarEm('/personagens');
    await usuario.click(screen.getByRole('button', { name: 'Entrar' }));
    await usuario.click(within(dialogo()).getByRole('button', { name: 'Cancelar' }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('escrita recusada com 401 encerra a sessão e abre a janela com o texto da API', async () => {
    api({
      [`GET /api/personagens/${HENRIQUE.id}`]: { corpo: HENRIQUE },
      'GET /api/relacoes': { corpo: [] },
      'GET /api/eventos': { corpo: [] },
      [`DELETE /api/personagens/${HENRIQUE.id}`]: {
        status: 401, corpo: problema(401, 'Não autenticado', 'Sua sessão expirou. Entre de novo.')
      }
    });
    const { usuario } = renderizarEm(`/personagens/${HENRIQUE.id}`, { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Excluir' }));
    await usuario.click(within(screen.getByRole('dialog', { name: /Excluir/ })).getByRole('button', { name: 'Excluir' }));
    expect(await within(await screen.findByRole('dialog', { name: 'Entrar' }))
      .findByText('Sua sessão expirou. Entre de novo.')).toBeInTheDocument();
    expect(screen.queryByText('Curador (curador)')).not.toBeInTheDocument();
    expect(localStorage.getItem(CHAVE_DA_SESSAO)).toBeNull();
  });
});
