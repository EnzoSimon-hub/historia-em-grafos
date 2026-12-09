import { screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from './testes/renderizar';
import { problema, simularFetch } from './testes/fetchFalso';
import { BOSWORTH, ELIZABETH, HENRIQUE, INGLATERRA, RICARDO, TIPOS_DO_CATALOGO } from './testes/acervo';

/*
 * Uma API inteira em memória, coerente entre as rotas: o que a jornada cria
 * numa tela aparece nas outras (ficha, grafo, painel), e excluir apaga as
 * relações da entidade, como a API real.
 */
function apiEmMemoria() {
  const acervo = {
    Personagem: [{ ...HENRIQUE }, { ...ELIZABETH }, { ...RICARDO }],
    Evento: [{ ...BOSWORTH }],
    Local: [{ ...INGLATERRA }]
  };
  let relacoes = [
    { origem: 'PER-0001', tipo: 'LUTOU_CONTRA', destino: 'PER-0003', descricao: null },
    { origem: 'PER-0001', tipo: 'PARTICIPOU_DA', destino: 'EVE-0001', descricao: null }
  ];
  let proximo = 4;
  const RECURSO = { personagens: 'Personagem', eventos: 'Evento', locais: 'Local' };
  const todas = () => Object.entries(acervo).flatMap(([entidade, lista]) => lista.map((e) => ({ ...e, entidade })));
  const achar = (id) => todas().find((e) => e.id === id);
  const ponta = (id) => ({ id, nome: achar(id).nome, entidade: achar(id).entidade });
  const comPontas = (r) => ({ ...r, origem: ponta(r.origem), destino: ponta(r.destino) });
  const naoExiste = (id) => ({ status: 404, corpo: problema(404, 'Recurso não encontrado', `Não existe entidade com id ${id}.`) });

  function responder({ metodo, caminho, busca, corpo }) {
    const [, , recurso, id] = caminho.split('/');
    if (caminho === '/api/sessao') return { corpo: { usuario: corpo.usuario, nome: 'Curador', papel: 'CURADOR', token: 'token-da-jornada', expiraEm: '2999-01-01T00:00:00Z' } };
    if (caminho === '/api/grafo') {
      return { corpo: { nos: todas().map(({ id: i, entidade, nome, ...atributos }) => ({ id: i, entidade, nome, atributos })), arestas: relacoes } };
    }
    if (caminho === '/api/relacoes/tipos') return { corpo: TIPOS_DO_CATALOGO };
    if (caminho === '/api/relacoes') {
      if (metodo === 'GET') {
        const alvo = busca.get('entidade');
        return { corpo: relacoes.filter((r) => r.origem === alvo || r.destino === alvo).map(comPontas) };
      }
      if (metodo === 'PUT') {
        relacoes.push({ descricao: null, ...corpo });
        return { status: 201, corpo: comPontas(corpo) };
      }
    }
    const lista = acervo[RECURSO[recurso]];
    if (!lista) return { status: 404, corpo: problema(404, 'Rota não encontrada', caminho) };
    if (!id && metodo === 'GET') return { corpo: lista };
    if (!id && metodo === 'POST') {
      const novo = { id: `PER-${String(proximo++).padStart(4, '0')}`, ...corpo };
      lista.push(novo);
      return { status: 201, corpo: novo };
    }
    const item = lista.find((e) => e.id === id);
    if (!item) return naoExiste(id);
    if (metodo === 'GET') return { corpo: item };
    if (metodo === 'PUT') {
      Object.assign(item, corpo);
      return { corpo: item };
    }
    if (metodo === 'DELETE') {
      lista.splice(lista.indexOf(item), 1);
      relacoes = relacoes.filter((r) => r.origem !== id && r.destino !== id);
      return { status: 204 };
    }
    return { status: 405, corpo: problema(405, 'Método não suportado', metodo) };
  }

  return simularFetch(new Proxy({}, { get: () => responder }));
}

const menu = () => screen.getByRole('navigation', { name: 'Navegação principal' });

describe('jornadas completas', () => {
  it('curador: entrar → consultar → visualizar → criar → editar → relacionar → ver no grafo → excluir no painel → sair', async () => {
    const falso = apiEmMemoria();
    const { usuario } = renderizarEm('/');
    await screen.findByRole('region', { name: 'Acervo em números' });

    /* Entrar */
    await usuario.click(screen.getByRole('button', { name: 'Entrar' }));
    const janela = screen.getByRole('dialog', { name: 'Entrar' });
    await usuario.type(within(janela).getByLabelText(/Usuário/), 'curador');
    await usuario.type(within(janela).getByLabelText(/Senha/), 'senha');
    await usuario.click(within(janela).getByRole('button', { name: 'Entrar' }));
    expect(await screen.findByText('Curador (curador)')).toBeInTheDocument();

    /* Consultar e visualizar */
    await usuario.click(within(menu()).getByRole('link', { name: 'Personagens' }));
    await usuario.click(await screen.findByRole('link', { name: 'Henrique VII' }));
    expect(await screen.findByRole('heading', { level: 2, name: 'Henrique VII' })).toBeInTheDocument();
    expect(await within(screen.getByRole('region', { name: 'Conexões' })).findByRole('link', { name: 'Ricardo III' })).toBeInTheDocument();

    /* Criar */
    await usuario.click(within(menu()).getByRole('link', { name: 'Personagens' }));
    await usuario.click(await screen.findByRole('link', { name: '+ Novo personagem' }));
    await usuario.type(screen.getByLabelText(/^Nome/), 'Jaime I');
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));
    expect(await screen.findByRole('heading', { level: 2, name: 'Jaime I' })).toBeInTheDocument();

    /* Editar */
    await usuario.click(screen.getByRole('link', { name: 'Editar' }));
    await screen.findByRole('heading', { level: 2, name: 'Editar Jaime I' });
    await waitFor(() => expect(screen.getByLabelText(/^Nome/)).toHaveValue('Jaime I'));
    await usuario.type(screen.getByLabelText('Dinastia'), 'Casa Stuart');
    await usuario.click(screen.getByRole('button', { name: 'Salvar alterações' }));
    expect(await screen.findByText('Personagem atualizado.')).toBeInTheDocument();
    expect(await screen.findByText('Casa Stuart', { selector: 'dd' })).toBeInTheDocument();

    /* Relacionar */
    await usuario.click(await screen.findByRole('link', { name: 'Criar relação' }));
    await screen.findByRole('heading', { level: 2, name: 'Nova relação' });
    await waitFor(() => expect(screen.getByLabelText(/^Origem/)).toHaveValue('PER-0004'));
    await usuario.selectOptions(screen.getByLabelText(/^Tipo/), 'PAI_DE');
    await usuario.selectOptions(screen.getByLabelText(/^Destino/), 'PER-0001');
    await usuario.click(screen.getByRole('button', { name: 'Salvar relação' }));
    const conexoes = await screen.findByRole('region', { name: 'Conexões' });
    expect(await within(conexoes).findByRole('link', { name: 'Henrique VII' })).toBeInTheDocument();
    expect(within(conexoes).getByText('PAI_DE →')).toBeInTheDocument();

    /* Ver no grafo */
    await usuario.click(within(menu()).getByRole('link', { name: 'Grafo' }));
    expect(await screen.findByText('Jaime I PAI_DE → Henrique VII')).toBeInTheDocument();

    /* Excluir no painel */
    await usuario.click(within(menu()).getByRole('link', { name: 'Painel' }));
    const tabela = await screen.findByRole('table', { name: 'Entidades do acervo' });
    const linha = within(tabela).getByRole('cell', { name: 'Jaime I' }).closest('tr');
    await usuario.click(within(linha).getByRole('button', { name: 'Excluir' }));
    const confirmacao = screen.getByRole('dialog', { name: 'Excluir Jaime I?' });
    expect(confirmacao).toHaveTextContent('1 relação ligada a esta entidade também será apagada.');
    await usuario.click(within(confirmacao).getByRole('button', { name: 'Excluir' }));
    expect(await screen.findByText('Jaime I excluído do acervo.')).toBeInTheDocument();
    await waitFor(() => expect(within(screen.getByRole('table', { name: 'Entidades do acervo' }))
      .queryByRole('cell', { name: 'Jaime I' })).not.toBeInTheDocument());

    /* Sair */
    await usuario.click(screen.getByRole('button', { name: 'Sair' }));
    expect(screen.getByRole('button', { name: 'Entrar' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: '+ Nova relação' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Excluir' })).not.toBeInTheDocument();

    /* Toda escrita levou o token; nenhuma leitura falhou. */
    const escritas = falso.mock.calls.filter(([url, op]) => op?.method && op.method !== 'GET' && url !== '/api/sessao');
    expect(escritas.map(([, op]) => op.method)).toEqual(['POST', 'PUT', 'PUT', 'DELETE']);
    expect(escritas.every(([, op]) => op.headers.Authorization === 'Bearer token-da-jornada')).toBe(true);
  });

  it.each([
    ['/', 'O acervo como uma rede, não como uma lista'],
    ['/grafo', 'Grafo de conexões'],
    ['/personagens', 'Personagens'],
    ['/personagens/PER-0001', 'Henrique VII'],
    ['/eventos', 'Eventos'],
    ['/eventos/EVE-0001', 'Batalha de Bosworth'],
    ['/locais', 'Locais'],
    ['/locais/LOC-0001', 'Inglaterra'],
    ['/painel', 'Painel do Curador']
  ])('visitante em %s não vê nenhum botão de escrita', async (caminho, titulo) => {
    apiEmMemoria();
    renderizarEm(caminho);
    expect(await screen.findByRole('heading', { level: 2, name: titulo })).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByText(/^Carregando/)).not.toBeInTheDocument());
    expect(screen.queryByRole('link', { name: /^\+ Nov/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Editar' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Excluir' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /^Remover/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Criar relação' })).not.toBeInTheDocument();
  });
});
