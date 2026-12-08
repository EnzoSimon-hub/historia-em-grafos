import { screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { GRAFO_DE_TESTE } from '../testes/acervo';

/** Grafo em memória: o DELETE tira o nó e as arestas dele, como a API. */
function api({ grafo = GRAFO_DE_TESTE, extras = {} } = {}) {
  let atual = structuredClone(grafo);
  const remover = (id) => {
    atual = { nos: atual.nos.filter((n) => n.id !== id), arestas: atual.arestas.filter((a) => a.origem !== id && a.destino !== id) };
    return { status: 204 };
  };
  return simularFetch({
    'GET /api/grafo': () => ({ corpo: atual }),
    'DELETE /api/personagens/PER-0001': () => remover('PER-0001'),
    'DELETE /api/locais/LOC-0002': () => remover('LOC-0002'),
    ...extras
  });
}

const tabela = () => screen.getByRole('table', { name: 'Entidades do acervo' });
const nomesNaTabela = () => within(tabela()).getAllByRole('row').slice(1).map((linha) => within(linha).getAllByRole('cell')[2].textContent);
const linhaDe = (nome) => within(tabela()).getByRole('cell', { name: nome }).closest('tr');
const numero = (rotulo) => within(screen.getByRole('region', { name: 'Acervo em números' })).getByText(rotulo).nextElementSibling;

async function abrir(caminho = '/painel', opcoes) {
  const tela = renderizarEm(caminho, opcoes);
  await screen.findByRole('table', { name: 'Entidades do acervo' });
  return tela;
}

describe('Painel', () => {
  it('visitante vê números e tabela, sem a coluna de ações', async () => {
    api();
    renderizarEm('/painel');
    expect(screen.getByRole('heading', { level: 2, name: 'Painel do Curador' })).toBeInTheDocument();
    expect(screen.getByText('Carregando acervo…')).toBeInTheDocument();
    await screen.findByRole('table', { name: 'Entidades do acervo' });
    expect(numero('Personagens')).toHaveTextContent('3');
    expect(numero('Relações')).toHaveTextContent('7');
    expect(nomesNaTabela()).toHaveLength(7);
    expect(within(linhaDe('Henrique VII')).getAllByRole('cell').map((c) => c.textContent)).toEqual(['PER-0001', 'Personagem', 'Henrique VII', '2']);
    expect(within(tabela()).queryByRole('columnheader', { name: 'Ações' })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: '+ Nova relação' })).not.toBeInTheDocument();
  });

  it('busca por nome filtra a tabela e fica na URL', async () => {
    api();
    const { usuario } = await abrir();
    await usuario.type(screen.getByRole('searchbox', { name: 'Buscar por nome' }), 'henrique');
    await usuario.click(screen.getByRole('button', { name: 'Buscar' }));
    await waitFor(() => expect(nomesNaTabela()).toEqual(['Henrique VII']));
  });

  it('filtro por tipo mostra só a espécie escolhida', async () => {
    api();
    const { usuario } = await abrir();
    await usuario.selectOptions(screen.getByLabelText('Tipo de entidade'), 'Local');
    expect(nomesNaTabela()).toEqual(['Inglaterra', 'York']);
  });

  it('?entidade=Evento abre já filtrado', async () => {
    api();
    await abrir('/painel?entidade=Evento');
    expect(screen.getByLabelText('Tipo de entidade')).toHaveValue('Evento');
    expect(nomesNaTabela()).toEqual(['Batalha de Bosworth', 'Derrota da Armada Espanhola']);
  });

  it('curador vê ações e atalhos de criação', async () => {
    api();
    await abrir('/painel', { curador: true });
    expect(within(tabela()).getByRole('columnheader', { name: 'Ações' })).toBeInTheDocument();
    expect(within(linhaDe('Henrique VII')).getByRole('link', { name: 'Editar' })).toHaveAttribute('href', '/personagens/PER-0001/editar');
    expect(within(linhaDe('York')).getByRole('link', { name: 'Editar' })).toHaveAttribute('href', '/locais/LOC-0002/editar');
    for (const [rotulo, destino] of [['+ Novo personagem', '/personagens/novo'], ['+ Novo evento', '/eventos/novo'],
      ['+ Novo local', '/locais/novo'], ['+ Nova relação', '/relacoes/nova']]) {
      expect(screen.getByRole('link', { name: rotulo })).toHaveAttribute('href', destino);
    }
  });

  it('excluir diz quantas relações vão junto, apaga e atualiza números e tabela', async () => {
    const falso = api();
    const { usuario } = await abrir('/painel', { curador: true });
    await usuario.click(within(linhaDe('Henrique VII')).getByRole('button', { name: 'Excluir' }));
    const dialogo = screen.getByRole('dialog', { name: 'Excluir Henrique VII?' });
    expect(dialogo).toHaveTextContent('2 relações ligadas a esta entidade também serão apagadas.');
    await usuario.click(within(dialogo).getByRole('button', { name: 'Excluir' }));
    expect(await screen.findByText('Henrique VII excluído do acervo.')).toBeInTheDocument();
    await waitFor(() => expect(numero('Personagens')).toHaveTextContent('2'));
    expect(numero('Relações')).toHaveTextContent('5');
    expect(nomesNaTabela()).not.toContain('Henrique VII');
    expect(falso.mock.calls.filter(([url]) => url === '/api/grafo')).toHaveLength(2);
  });

  it('uma relação e nenhuma relação têm frases próprias', async () => {
    const vazio = { id: 'LOC-0003', entidade: 'Local', nome: 'Escócia', atributos: { tipo: 'Reino', descricao: null } };
    api({ grafo: { ...GRAFO_DE_TESTE, nos: [...GRAFO_DE_TESTE.nos, vazio] } });
    const { usuario } = await abrir('/painel', { curador: true });
    await usuario.click(within(linhaDe('York')).getByRole('button', { name: 'Excluir' }));
    expect(screen.getByRole('dialog')).toHaveTextContent('1 relação ligada a esta entidade também será apagada.');
    await usuario.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Cancelar' }));
    await usuario.click(within(linhaDe('Escócia')).getByRole('button', { name: 'Excluir' }));
    expect(screen.getByRole('dialog')).toHaveTextContent('Nenhuma relação está ligada a esta entidade.');
  });

  it('erro ao excluir aparece no diálogo', async () => {
    api({ extras: { 'DELETE /api/personagens/PER-0001': { status: 503, corpo: problema(503, 'Indisponível', 'O banco de dados não está acessível no momento. Tente novamente.') } } });
    const { usuario } = await abrir('/painel', { curador: true });
    await usuario.click(within(linhaDe('Henrique VII')).getByRole('button', { name: 'Excluir' }));
    await usuario.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Excluir' }));
    expect(await within(screen.getByRole('dialog')).findByText('O banco de dados não está acessível no momento. Tente novamente.')).toBeInTheDocument();
  });

  it('o erro de uma exclusão não aparece no diálogo da próxima', async () => {
    api({ extras: { 'DELETE /api/personagens/PER-0001': { status: 503, corpo: problema(503, 'Indisponível', 'O banco de dados não está acessível no momento. Tente novamente.') } } });
    const { usuario } = await abrir('/painel', { curador: true });
    await usuario.click(within(linhaDe('Henrique VII')).getByRole('button', { name: 'Excluir' }));
    await usuario.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Excluir' }));
    await within(screen.getByRole('dialog')).findByText(/O banco de dados não está acessível/);
    await usuario.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Cancelar' }));
    await usuario.click(within(linhaDe('Ricardo III')).getByRole('button', { name: 'Excluir' }));
    const dialogo = screen.getByRole('dialog', { name: 'Excluir Ricardo III?' });
    expect(within(dialogo).queryByText(/O banco de dados não está acessível/)).not.toBeInTheDocument();
  });

  it('API desligada mostra a mensagem e Tentar de novo refaz a consulta', async () => {
    let ligada = false;
    simularFetch({ 'GET /api/grafo': () => (ligada ? { corpo: GRAFO_DE_TESTE } : { status: 500, texto: '' }) });
    const { usuario } = renderizarEm('/painel');
    expect(await screen.findByText(/Não foi possível falar com a API/)).toBeInTheDocument();
    ligada = true;
    await usuario.click(screen.getByRole('button', { name: 'Tentar de novo' }));
    expect(await screen.findByRole('table', { name: 'Entidades do acervo' })).toBeInTheDocument();
  });
});
