import { screen, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { HENRIQUE } from '../testes/acervo';

const chamadas = (fetchFalso, metodo) => fetchFalso.mock.calls.filter(([, opcoes]) => opcoes?.method === metodo);
const corpoDe = (chamada) => JSON.parse(chamada[1].body);
const ANA = { id: 'PER-0007', nome: 'Ana Bolena', dinastia: 'Casa Tudor', nascimento: 1501, morte: null, regiao: null };

describe('EdicaoPersonagem — criar', () => {
  it('erros de validação não chamam a API e focam o primeiro campo', async () => {
    const fetchFalso = simularFetch({});
    const { usuario } = renderizarEm('/personagens/novo', { curador: true });
    expect(screen.getByRole('heading', { level: 2, name: 'Novo personagem' })).toBeInTheDocument();
    await usuario.type(screen.getByLabelText('Ano de nascimento'), '1457');
    await usuario.type(screen.getByLabelText('Ano de morte'), '1400');
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));

    expect(screen.getByRole('alert')).toHaveTextContent('Corrija os campos destacados.');
    expect(screen.getByLabelText(/^Nome/)).toHaveAccessibleDescription(expect.stringContaining('é obrigatório'));
    expect(screen.getByLabelText('Ano de morte')).toHaveAccessibleDescription(expect.stringContaining('não pode ser anterior ao nascimento'));
    expect(screen.getByLabelText(/^Nome/)).toHaveFocus();
    expect(chamadas(fetchFalso, 'POST')).toHaveLength(0);
  });

  it('envia, avisa e abre a ficha do novo personagem', async () => {
    const fetchFalso = simularFetch({
      'POST /api/personagens': { status: 201, corpo: ANA },
      'GET /api/personagens/PER-0007': { corpo: ANA }
    });
    const { usuario } = renderizarEm('/personagens/novo', { curador: true });
    await usuario.type(screen.getByLabelText(/^Nome/), ' Ana Bolena ');
    await usuario.type(screen.getByLabelText('Dinastia'), 'Casa Tudor');
    await usuario.type(screen.getByLabelText('Ano de nascimento'), '1501');
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));

    expect(await screen.findByRole('heading', { level: 2, name: 'Ana Bolena' })).toBeInTheDocument();
    expect(screen.getByText('Personagem criado.')).toBeInTheDocument();
    expect(corpoDe(chamadas(fetchFalso, 'POST')[0])).toEqual({
      nome: 'Ana Bolena', dinastia: 'Casa Tudor', regiao: null, nascimento: 1501, morte: null
    });
  });

  it('400 do servidor aparece no campo correspondente', async () => {
    simularFetch({
      'POST /api/personagens': {
        status: 400,
        corpo: problema(400, 'Dados inválidos', 'Há campos inválidos.', {
          erros: [{ campo: 'regiao', mensagem: 'deve ter no máximo 80 caracteres' }]
        })
      }
    });
    const { usuario } = renderizarEm('/personagens/novo', { curador: true });
    await usuario.type(screen.getByLabelText(/^Nome/), 'Ana Bolena');
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));
    await waitFor(() => expect(screen.getByLabelText('Região'))
      .toHaveAccessibleDescription(expect.stringContaining('deve ter no máximo 80 caracteres')));
    expect(screen.getByRole('alert')).toHaveTextContent('Corrija os campos destacados.');
  });

  it('409 aparece no resumo do formulário', async () => {
    simularFetch({
      'POST /api/personagens': {
        status: 409, corpo: problema(409, 'Conflito', 'O registro conflita com outro já gravado. Tente novamente.')
      }
    });
    const { usuario } = renderizarEm('/personagens/novo', { curador: true });
    await usuario.type(screen.getByLabelText(/^Nome/), 'Ana Bolena');
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('O registro conflita com outro já gravado.');
    expect(screen.getByRole('heading', { level: 2, name: 'Novo personagem' })).toBeInTheDocument();
  });

  it('duplo clique em Salvar envia uma vez só', async () => {
    const fetchFalso = simularFetch({ 'POST /api/personagens': () => new Promise(() => {}) });
    const { usuario } = renderizarEm('/personagens/novo', { curador: true });
    await usuario.type(screen.getByLabelText(/^Nome/), 'Ana Bolena');
    await usuario.dblClick(screen.getByRole('button', { name: 'Salvar personagem' }));
    expect(screen.getByRole('button', { name: 'Salvando…' })).toBeDisabled();
    expect(chamadas(fetchFalso, 'POST')).toHaveLength(1);
  });

  it('campos de ano não usam o teclado só de dígitos (o do iPhone não tem o sinal de menos)', () => {
    simularFetch({});
    renderizarEm('/personagens/novo', { curador: true });
    for (const rotulo of ['Ano de nascimento', 'Ano de morte']) {
      expect(screen.getByLabelText(rotulo)).not.toHaveAttribute('inputmode', 'numeric');
    }
  });

  it('Cancelar volta para a lista', () => {
    simularFetch({});
    renderizarEm('/personagens/novo', { curador: true });
    expect(screen.getByRole('link', { name: 'Cancelar' })).toHaveAttribute('href', '/personagens');
  });
});

describe('EdicaoPersonagem — editar', () => {
  it('carrega os valores, envia PUT e volta para a ficha atualizada', async () => {
    let atual = { ...HENRIQUE };
    const fetchFalso = simularFetch({
      'GET /api/personagens/PER-0001': () => ({ corpo: atual }),
      'PUT /api/personagens/PER-0001': (requisicao) => {
        atual = { id: 'PER-0001', ...requisicao.corpo };
        return { corpo: atual };
      }
    });
    const { usuario } = renderizarEm('/personagens/PER-0001/editar', { curador: true });
    expect(screen.getByText('Carregando personagem…')).toBeInTheDocument();
    expect(await screen.findByRole('heading', { level: 2, name: 'Editar Henrique VII' })).toBeInTheDocument();
    expect(screen.getByLabelText(/^Nome/)).toHaveValue('Henrique VII');
    expect(screen.getByLabelText('Ano de nascimento')).toHaveValue('1457');
    expect(screen.getByRole('link', { name: 'Cancelar' })).toHaveAttribute('href', '/personagens/PER-0001');

    await usuario.clear(screen.getByLabelText(/^Nome/));
    await usuario.type(screen.getByLabelText(/^Nome/), 'Henrique Tudor');
    await usuario.click(screen.getByRole('button', { name: 'Salvar alterações' }));

    expect(await screen.findByRole('heading', { level: 2, name: 'Henrique Tudor' })).toBeInTheDocument();
    expect(screen.getByText('Personagem atualizado.')).toBeInTheDocument();
    expect(corpoDe(chamadas(fetchFalso, 'PUT')[0])).toEqual({
      nome: 'Henrique Tudor', dinastia: 'Casa Tudor', regiao: 'Inglaterra', nascimento: 1457, morte: 1509
    });
  });

  it('id inexistente mostra não encontrado sem formulário', async () => {
    simularFetch({});
    renderizarEm('/personagens/PER-0099/editar', { curador: true });
    expect(await screen.findByText('Personagem não encontrado.')).toBeInTheDocument();
    expect(screen.queryByLabelText(/^Nome/)).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Salvar/ })).not.toBeInTheDocument();
  });
});
describe('EdicaoPersonagem — fonte e revisão', () => {
  const CONTRIBUICAO = { id: 'CON-0001', operacao: 'CRIAR_PERSONAGEM', estado: 'PENDENTE', dados: {}, fonte: 'Ives 2004' };

  it('novato envia para revisão: vai para a fila, não para o acervo', async () => {
    const fetchFalso = simularFetch({
      'POST /api/contribuicoes': { status: 201, corpo: CONTRIBUICAO },
      'GET /api/contribuicoes': { corpo: [CONTRIBUICAO] }
    });
    const { usuario } = renderizarEm('/personagens/novo', { papel: 'NOVATO' });
    await usuario.type(screen.getByLabelText(/^Nome/), 'Ana Bolena');
    await usuario.type(screen.getByLabelText(/^Fonte/), 'Ives 2004');
    await usuario.click(screen.getByRole('button', { name: 'Enviar para revisão' }));

    expect(await screen.findByText('Enviado para revisão. Aparece no acervo depois de aprovado.')).toBeInTheDocument();
    expect(await screen.findByRole('heading', { level: 2, name: 'Minhas contribuições' })).toBeInTheDocument();
    const posts = chamadas(fetchFalso, 'POST');
    expect(posts.map(([url]) => url)).toEqual(['/api/contribuicoes']);
    expect(corpoDe(posts[0])).toEqual({
      operacao: 'CRIAR_PERSONAGEM', alvo: null,
      dados: { nome: 'Ana Bolena', dinastia: null, regiao: null, nascimento: null, morte: null, fonte: 'Ives 2004' }
    });
  });

  it('novato sem fonte: erro no campo e nada é enviado', async () => {
    const fetchFalso = simularFetch({});
    const { usuario } = renderizarEm('/personagens/novo', { papel: 'NOVATO' });
    await usuario.type(screen.getByLabelText(/^Nome/), 'Ana Bolena');
    await usuario.click(screen.getByRole('button', { name: 'Enviar para revisão' }));

    expect(screen.getByLabelText(/^Fonte/)).toHaveAccessibleDescription(expect.stringContaining('é obrigatória'));
    expect(chamadas(fetchFalso, 'POST')).toHaveLength(0);
  });

  it('confiável também precisa de fonte, mas publica direto', async () => {
    const fetchFalso = simularFetch({
      'POST /api/personagens': { status: 201, corpo: ANA },
      'GET /api/personagens/PER-0007': { corpo: ANA }
    });
    const { usuario } = renderizarEm('/personagens/novo', { papel: 'CONFIAVEL' });
    await usuario.type(screen.getByLabelText(/^Nome/), 'Ana Bolena');
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));
    expect(screen.getByLabelText(/^Fonte/)).toHaveAccessibleDescription(expect.stringContaining('é obrigatória'));
    await usuario.type(screen.getByLabelText(/^Fonte/), 'Ives 2004');
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));
    expect(await screen.findByText('Personagem criado.')).toBeInTheDocument();
    expect(chamadas(fetchFalso, 'POST')[0][0]).toBe('/api/personagens');
  });

  it('curador cria sem fonte, direto no acervo', async () => {
    const fetchFalso = simularFetch({
      'POST /api/personagens': { status: 201, corpo: ANA },
      'GET /api/personagens/PER-0007': { corpo: ANA }
    });
    const { usuario } = renderizarEm('/personagens/novo', { curador: true });
    await usuario.type(screen.getByLabelText(/^Nome/), 'Ana Bolena');
    await usuario.click(screen.getByRole('button', { name: 'Salvar personagem' }));
    expect(await screen.findByText('Personagem criado.')).toBeInTheDocument();
    expect(chamadas(fetchFalso, 'POST').map(([url]) => url)).toEqual(['/api/personagens']);
  });

  it('novato editando propõe EDITAR_PERSONAGEM com o alvo', async () => {
    const fetchFalso = simularFetch({
      [`GET /api/personagens/${HENRIQUE.id}`]: { corpo: HENRIQUE },
      'POST /api/contribuicoes': { status: 201, corpo: { ...CONTRIBUICAO, operacao: 'EDITAR_PERSONAGEM' } },
      'GET /api/contribuicoes': { corpo: [] }
    });
    const { usuario } = renderizarEm(`/personagens/${HENRIQUE.id}/editar`, { papel: 'NOVATO' });
    await usuario.type(await screen.findByLabelText(/^Fonte/), 'Chrimes 1972');
    await usuario.click(screen.getByRole('button', { name: 'Enviar para revisão' }));
    await screen.findByText('Enviado para revisão. Aparece no acervo depois de aprovado.');
    const corpo = corpoDe(chamadas(fetchFalso, 'POST')[0]);
    expect(corpo.operacao).toBe('EDITAR_PERSONAGEM');
    expect(corpo.alvo).toBe(HENRIQUE.id);
    expect(corpo.dados.fonte).toBe('Chrimes 1972');
    expect(chamadas(fetchFalso, 'PUT')).toHaveLength(0);
  });
});
