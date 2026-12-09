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

/*
 * API em memória com contas e papéis: o token diz quem está pedindo, o novato
 * só propõe (403 nas escritas diretas), o curador aprova e promove.
 */
function apiComContas() {
  const usuarios = { curador: { nome: 'Curador', senha: 'senha-do-curador', papel: 'CURADOR' } };
  const personagens = [{ ...HENRIQUE }, { ...ELIZABETH }, { ...RICARDO }];
  const relacoes = [];
  const contribuicoes = [];
  let proximo = 4;
  const todas = () => personagens.map((p) => ({ ...p, entidade: 'Personagem' }));
  const ponta = (id) => ({ id, nome: personagens.find((p) => p.id === id).nome, entidade: 'Personagem' });
  const quem = (cabecalhos) => (cabecalhos.Authorization ?? '').replace('Bearer token-', '') || null;
  const papelDe = (login) => usuarios[login]?.papel;
  const proibido = { status: 403, corpo: problema(403, 'Sem permissão', 'Novatos enviam mudanças como contribuição, para revisão.') };
  const contar = (login, estado) => contribuicoes.filter((c) => c.enviadaPor === login && c.estado === estado).length;

  function responder({ metodo, caminho, busca, corpo, cabecalhos }) {
    const login = quem(cabecalhos);
    const partes = caminho.split('/');
    if (caminho === '/api/usuarios' && metodo === 'POST') {
      usuarios[corpo.login] = { nome: corpo.nome, senha: corpo.senha, papel: 'NOVATO' };
      return { status: 201, corpo: { login: corpo.login, nome: corpo.nome, papel: 'NOVATO' } };
    }
    if (caminho === '/api/usuarios') {
      return { corpo: Object.entries(usuarios).map(([l, u]) => ({ login: l, nome: u.nome, papel: u.papel,
        aprovadas: contar(l, 'APROVADA'), recusadas: contar(l, 'RECUSADA'), pendentes: contar(l, 'PENDENTE') })) };
    }
    if (partes[2] === 'usuarios' && partes[4] === 'papel') {
      usuarios[partes[3]].papel = corpo.papel;
      return { corpo: { login: partes[3], ...usuarios[partes[3]] } };
    }
    if (caminho === '/api/sessao') {
      const u = usuarios[corpo.usuario];
      if (!u || u.senha !== corpo.senha) return { status: 401, corpo: problema(401, 'Não autenticado', 'Usuário ou senha incorretos.') };
      return { corpo: { usuario: corpo.usuario, nome: u.nome, papel: u.papel, token: `token-${corpo.usuario}`, expiraEm: '2999-01-01T00:00:00Z' } };
    }
    if (caminho === '/api/grafo') {
      return { corpo: { nos: todas().map(({ id, entidade, nome, ...atributos }) => ({ id, entidade, nome, atributos })), arestas: relacoes } };
    }
    if (caminho === '/api/relacoes/tipos') return { corpo: TIPOS_DO_CATALOGO };
    if (caminho === '/api/relacoes') {
      const alvo = busca.get('entidade');
      return { corpo: relacoes.filter((r) => r.origem === alvo || r.destino === alvo)
        .map((r) => ({ ...r, origem: ponta(r.origem), destino: ponta(r.destino) })) };
    }
    if (caminho === '/api/contribuicoes' && metodo === 'POST') {
      const nova = { id: `CON-${String(contribuicoes.length + 1).padStart(4, '0')}`, ...corpo, fonte: corpo.dados.fonte,
        estado: 'PENDENTE', enviadaPor: login, atual: null, criadaEm: '2026-12-09T10:00:00Z', motivo: null,
        parecer: { veredito: 'SEM_DADOS', explicacao: 'O Wikidata não decide.', evidencias: [] } };
      contribuicoes.push(nova);
      return { status: 201, corpo: nova };
    }
    if (caminho === '/api/contribuicoes') {
      const visiveis = contribuicoes.filter((c) => (papelDe(login) === 'CURADOR' || c.enviadaPor === login)
        && (!busca.get('estado') || c.estado === busca.get('estado')));
      return { corpo: visiveis.map((c) => ({ ...c, aprovadasDoAutor: contar(c.enviadaPor, 'APROVADA'), recusadasDoAutor: contar(c.enviadaPor, 'RECUSADA') })) };
    }
    if (partes[2] === 'contribuicoes' && partes[4] === 'aprovar') {
      const c = contribuicoes.find((x) => x.id === partes[3]);
      relacoes.push({ ...c.dados, autor: c.enviadaPor });
      c.estado = 'APROVADA';
      return { corpo: c };
    }
    if (partes[2] === 'personagens') {
      const id = partes[3];
      if (!id && metodo === 'GET') return { corpo: personagens };
      if (!id && metodo === 'POST') {
        if (papelDe(login) === 'NOVATO') return proibido;
        const novo = { id: `PER-${String(proximo++).padStart(4, '0')}`, dinastia: null, regiao: null, nascimento: null,
          morte: null, ...corpo, autor: login };
        personagens.push(novo);
        return { status: 201, corpo: novo };
      }
      const item = personagens.find((p) => p.id === id);
      return item ? { corpo: item } : { status: 404, corpo: problema(404, 'Recurso não encontrado', id) };
    }
    if (metodo === 'GET') return { corpo: [] };
    return { status: 404, corpo: problema(404, 'Rota não encontrada', caminho) };
  }

  return simularFetch(new Proxy({}, { get: () => responder }));
}

async function entrarComo(usuario, login, senha) {
  await usuario.click(screen.getByRole('button', { name: 'Entrar' }));
  const janela = screen.getByRole('dialog', { name: 'Entrar' });
  await usuario.type(within(janela).getByLabelText(/Usuário/), login);
  await usuario.type(within(janela).getByLabelText(/Senha/), senha);
  await usuario.click(within(janela).getByRole('button', { name: 'Entrar' }));
}

describe('jornada da confiança conquistada', () => {
  it('cadastrar → propor → curador aprova e promove → agora publica direto, com fonte e autor', async () => {
    const falso = apiComContas();
    const { usuario } = renderizarEm('/cadastro');
    const campoDoForm = (rotulo) => screen.getByLabelText(new RegExp(`^${rotulo}`));

    /* 1. Ana cria a conta e já entra como novata. */
    await usuario.type(campoDoForm('Login'), 'ana');
    await usuario.type(campoDoForm('Nome'), 'Ana Lima');
    await usuario.type(campoDoForm('Senha'), 'segredo123');
    await usuario.click(screen.getByRole('button', { name: 'Criar conta' }));
    expect(await screen.findByText('Ana Lima (novato)')).toBeInTheDocument();

    /* 2. Propõe "Henrique VII PAI_DE Elizabeth I" com fonte: vai para a fila, não para o acervo. */
    await usuario.click(within(menu()).getByRole('link', { name: 'Personagens' }));
    await usuario.click(await screen.findByRole('link', { name: 'Henrique VII' }));
    await usuario.click(await screen.findByRole('link', { name: 'Criar relação' }));
    await waitFor(() => expect(within(campoDoForm('Origem')).getAllByRole('option').length).toBeGreaterThan(1));
    await usuario.selectOptions(campoDoForm('Tipo'), 'PAI_DE');
    await usuario.selectOptions(campoDoForm('Destino'), 'PER-0002');
    await usuario.type(campoDoForm('Fonte'), 'Starkey 2008');
    await usuario.click(screen.getByRole('button', { name: 'Enviar para revisão' }));
    expect(await screen.findByText('Enviado para revisão. Aparece no acervo depois de aprovado.')).toBeInTheDocument();
    expect(await screen.findByText('Esperando revisão')).toBeInTheDocument();
    await usuario.click(screen.getByRole('button', { name: 'Sair' }));

    /* 3. O curador vê na fila, aprova e promove a Ana. */
    await entrarComo(usuario, 'curador', 'senha-do-curador');
    expect(await screen.findByText('Curador (curador)')).toBeInTheDocument();
    await usuario.click(within(menu()).getByRole('link', { name: 'Painel' }));
    await usuario.click(await screen.findByRole('tab', { name: 'Fila de revisão' }));
    const item = (await screen.findByText('Nova relação: Henrique VII —PAI_DE→ Elizabeth I')).closest('article');
    expect(within(item).getByText('ana (0 aprovadas, 0 recusadas)')).toBeInTheDocument();
    await usuario.click(within(item).getByRole('button', { name: 'Aprovar' }));
    expect(await screen.findByText('Contribuição aprovada e publicada.')).toBeInTheDocument();
    await usuario.click(screen.getByRole('tab', { name: 'Pessoas' }));
    const linha = (await screen.findByRole('cell', { name: 'Ana Lima' })).closest('tr');
    expect(within(linha).getByRole('cell', { name: '1' })).toBeInTheDocument();
    await usuario.click(within(linha).getByRole('button', { name: 'Tornar confiável' }));
    expect(await screen.findByText('Ana Lima agora é confiável.')).toBeInTheDocument();
    await usuario.click(screen.getByRole('button', { name: 'Sair' }));

    /* 4. A Ana, agora confiável, publica direto (POST em /api/personagens). */
    await entrarComo(usuario, 'ana', 'segredo123');
    expect(await screen.findByText('Ana Lima (confiável)')).toBeInTheDocument();
    await usuario.click(within(menu()).getByRole('link', { name: 'Personagens' }));
    await usuario.click(await screen.findByRole('link', { name: '+ Novo personagem' }));
    await usuario.type(campoDoForm('Nome'), 'Ana Bolena');
    await usuario.type(campoDoForm('Fonte'), 'Ives 2004');
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));
    expect(await screen.findByText('Personagem criado.')).toBeInTheDocument();
    expect(await screen.findByRole('heading', { level: 2, name: 'Ana Bolena' })).toBeInTheDocument();
    expect(screen.getByText('Ives 2004')).toBeInTheDocument();
    const posts = falso.mock.calls.filter(([url, op]) => op?.method === 'POST' && url === '/api/personagens');
    expect(posts).toHaveLength(1);

    /* 5. A relação aprovada aparece na ficha com a fonte e o nome de quem propôs. */
    await usuario.click(within(menu()).getByRole('link', { name: 'Personagens' }));
    await usuario.click(await screen.findByRole('link', { name: 'Henrique VII' }));
    expect(await screen.findByText('Fonte: Starkey 2008 · por ana')).toBeInTheDocument();
  });
});
