import { screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { INGLATERRA, YORK } from '../testes/acervo';

const chamadas = (falso, metodo) => falso.mock.calls.filter(([, opcoes]) => opcoes?.method === metodo);
const corpoDe = (chamada) => JSON.parse(chamada[1].body);

/** API de locais em memória: POST cria LOC-0004, PUT altera, DELETE remove. */
function apiDeLocais(extras = {}) {
  const acervo = [{ ...INGLATERRA }, { ...YORK }];
  const porId = (id) => acervo.find((l) => l.id === id);
  const rotasDe = (id) => ({
    [`GET /api/locais/${id}`]: () => (porId(id)
      ? { corpo: porId(id) }
      : { status: 404, corpo: problema(404, 'Recurso não encontrado', `Não existe local com id ${id}.`) }),
    [`PUT /api/locais/${id}`]: ({ corpo }) => {
      Object.assign(porId(id), corpo);
      return { corpo: porId(id) };
    },
    [`DELETE /api/locais/${id}`]: () => {
      acervo.splice(acervo.indexOf(porId(id)), 1);
      return { status: 204 };
    }
  });
  const rotas = {
    'GET /api/locais': ({ busca }) => {
      const nome = (busca.get('nome') ?? '').toLowerCase();
      return { corpo: acervo.filter((l) => l.nome.toLowerCase().includes(nome)) };
    },
    'POST /api/locais': ({ corpo }) => {
      const novo = { id: 'LOC-0004', ...corpo };
      acervo.push(novo);
      Object.assign(rotas, rotasDe(novo.id));
      return { status: 201, corpo: novo };
    },
    'GET /api/relacoes': { corpo: [] },
    ...rotasDe(INGLATERRA.id),
    ...rotasDe(YORK.id),
    ...extras
  };
  return simularFetch(rotas);
}

describe('Locais', () => {
  it('lista os locais com o tipo e busca por nome na API', async () => {
    const falso = apiDeLocais();
    const { usuario } = renderizarEm('/locais');
    expect(screen.getByText('Carregando locais…')).toBeInTheDocument();
    const cartao = (await screen.findByRole('link', { name: 'Inglaterra' })).closest('article');
    expect(within(cartao).getByText('Reino')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'York' })).toHaveAttribute('href', '/locais/LOC-0002');

    await usuario.type(screen.getByRole('searchbox', { name: 'Buscar por nome' }), 'york');
    await usuario.click(screen.getByRole('button', { name: 'Buscar' }));
    await waitFor(() => expect(falso).toHaveBeenLastCalledWith('/api/locais?nome=york', expect.anything()));
    await waitFor(() => expect(screen.queryByRole('link', { name: 'Inglaterra' })).not.toBeInTheDocument());
  });

  it('ficha mostra os atributos do local', async () => {
    apiDeLocais();
    renderizarEm('/locais/LOC-0001');
    expect(await screen.findByRole('heading', { level: 2, name: 'Inglaterra' })).toBeInTheDocument();
    const atributos = document.querySelector('dl.atributos');
    const valor = (rotulo) => within(atributos).getByText(rotulo).nextElementSibling;
    expect(valor('Tipo')).toHaveTextContent('Reino');
    expect(valor('Descrição')).toHaveTextContent('—');
    expect(valor('Identificador')).toHaveTextContent('LOC-0001');
  });

  it('id inexistente mostra não encontrado', async () => {
    apiDeLocais();
    renderizarEm('/locais/LOC-0099');
    expect(await screen.findByText('Local não encontrado.')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Voltar para a lista' })).toHaveAttribute('href', '/locais');
  });

  it('curador cria um local: valida, envia aparado e abre a ficha', async () => {
    const falso = apiDeLocais();
    const { usuario } = renderizarEm('/locais', { curador: true });
    await usuario.click(await screen.findByRole('link', { name: '+ Novo local' }));
    expect(screen.getByRole('heading', { level: 2, name: 'Novo local' })).toBeInTheDocument();
    await usuario.click(screen.getByRole('button', { name: 'Salvar local' }));
    expect(screen.getByLabelText(/^Nome/)).toHaveAccessibleDescription(expect.stringContaining('é obrigatório'));
    expect(chamadas(falso, 'POST')).toHaveLength(0);

    await usuario.type(screen.getByLabelText(/^Nome/), '  Londres ');
    await usuario.type(screen.getByLabelText('Tipo'), 'Cidade');
    await usuario.click(screen.getByRole('button', { name: 'Salvar local' }));
    expect(await screen.findByRole('heading', { level: 2, name: 'Londres' })).toBeInTheDocument();
    expect(screen.getByText('Local criado.')).toBeInTheDocument();
    expect(corpoDe(chamadas(falso, 'POST')[0])).toEqual({ nome: 'Londres', tipo: 'Cidade', descricao: null });
  });

  it('400 da API aparece embaixo do campo', async () => {
    apiDeLocais({
      'POST /api/locais': {
        status: 400,
        corpo: problema(400, 'Dados inválidos', 'Há campos inválidos.', { erros: [{ campo: 'tipo', mensagem: 'tipo recusado' }] })
      }
    });
    const { usuario } = renderizarEm('/locais/novo', { curador: true });
    await usuario.type(screen.getByLabelText(/^Nome/), 'Londres');
    await usuario.click(screen.getByRole('button', { name: 'Salvar local' }));
    await waitFor(() => expect(screen.getByLabelText('Tipo')).toHaveAccessibleDescription(expect.stringContaining('tipo recusado')));
  });

  it('curador edita: PUT e volta para a ficha atualizada', async () => {
    const falso = apiDeLocais();
    const { usuario } = renderizarEm('/locais/LOC-0002/editar', { curador: true });
    expect(await screen.findByRole('heading', { level: 2, name: 'Editar York' })).toBeInTheDocument();
    expect(screen.getByLabelText('Tipo')).toHaveValue('Cidade');
    await usuario.type(screen.getByLabelText('Descrição'), 'Cidade murada do norte.');
    await usuario.click(screen.getByRole('button', { name: 'Salvar alterações' }));
    expect(await screen.findByText('Local atualizado.')).toBeInTheDocument();
    expect(await screen.findByText('Cidade murada do norte.')).toBeInTheDocument();
    expect(corpoDe(chamadas(falso, 'PUT')[0])).toEqual({ nome: 'York', tipo: 'Cidade', descricao: 'Cidade murada do norte.' });
  });

  it('curador exclui: confirma, DELETE e volta para a lista sem o local', async () => {
    const falso = apiDeLocais();
    const { usuario } = renderizarEm('/locais/LOC-0002', { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Excluir' }));
    const dialogo = screen.getByRole('dialog', { name: 'Excluir York?' });
    expect(dialogo).toHaveTextContent('As relações ligadas a ele também serão apagadas.');
    await usuario.click(within(dialogo).getByRole('button', { name: 'Excluir' }));
    expect(await screen.findByRole('heading', { level: 2, name: 'Locais' })).toBeInTheDocument();
    expect(screen.getByText('Local excluído.')).toBeInTheDocument();
    expect(await screen.findByRole('link', { name: 'Inglaterra' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'York' })).not.toBeInTheDocument();
    expect(chamadas(falso, 'DELETE')).toHaveLength(1);
  });

  it('visitante não vê criar, editar nem excluir', async () => {
    apiDeLocais();
    renderizarEm('/locais/LOC-0001');
    await screen.findByRole('heading', { level: 2, name: 'Inglaterra' });
    expect(screen.queryByRole('link', { name: 'Editar' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Excluir' })).not.toBeInTheDocument();
  });
});
