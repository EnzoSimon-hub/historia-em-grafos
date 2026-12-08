import { screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { simularFetch } from '../testes/fetchFalso';
import { ARMADA, BOSWORTH, HENRIQUE, RICARDO } from '../testes/acervo';

const chamadas = (fetchFalso, metodo) => fetchFalso.mock.calls.filter(([, opcoes]) => opcoes?.method === metodo);
const corpoDe = (chamada) => JSON.parse(chamada[1].body);

describe('Eventos', () => {
  it('lista eventos e busca por nome na API', async () => {
    const fetchFalso = simularFetch({
      'GET /api/eventos': (requisicao) => ({
        corpo: requisicao.busca.get('nome') === 'Armada' ? [ARMADA] : [BOSWORTH, ARMADA]
      })
    });
    const { usuario } = renderizarEm('/eventos', { curador: true });
    expect(screen.getByText('Carregando eventos…')).toBeInTheDocument();
    const cartao = (await screen.findByRole('link', { name: 'Batalha de Bosworth' })).closest('article');
    expect(within(cartao).getByText('22 de agosto de 1485')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: '+ Novo evento' })).toHaveAttribute('href', '/eventos/novo');

    await usuario.type(screen.getByRole('searchbox', { name: 'Buscar por nome' }), 'Armada');
    await usuario.click(screen.getByRole('button', { name: 'Buscar' }));
    await waitFor(() => expect(fetchFalso).toHaveBeenLastCalledWith('/api/eventos?nome=Armada', expect.anything()));
    await waitFor(() => expect(screen.queryByRole('link', { name: 'Batalha de Bosworth' })).not.toBeInTheDocument());
    expect(await screen.findByRole('link', { name: 'Derrota da Armada Espanhola' })).toBeInTheDocument();
  });

  it('ficha do evento mostra os atributos e as conexões (quem participou chega ←)', async () => {
    const ponta = (entidade, { id, nome }) => ({ id, nome, entidade });
    simularFetch({
      'GET /api/eventos/EVE-0001': { corpo: BOSWORTH },
      'GET /api/relacoes': {
        corpo: [
          { origem: ponta('Personagem', HENRIQUE), tipo: 'PARTICIPOU_DA', destino: ponta('Evento', BOSWORTH), descricao: 'Venceu e foi coroado.' },
          { origem: ponta('Personagem', RICARDO), tipo: 'PARTICIPOU_DA', destino: ponta('Evento', BOSWORTH), descricao: null }
        ]
      }
    });
    renderizarEm('/eventos/EVE-0001', { curador: true });
    expect(await screen.findByRole('heading', { level: 2, name: 'Batalha de Bosworth' })).toBeInTheDocument();
    expect(screen.getByText('Encerrou a Guerra das Rosas.')).toBeInTheDocument();
    const conexoes = screen.getByRole('region', { name: 'Conexões' });
    expect(await within(conexoes).findByRole('link', { name: 'Henrique VII' })).toHaveAttribute('href', '/personagens/PER-0001');
    expect(within(conexoes).getAllByText('PARTICIPOU_DA ←')).toHaveLength(2);
    expect(within(conexoes).getByText('Venceu e foi coroado.')).toBeInTheDocument();
    expect(within(conexoes).getByRole('link', { name: 'Ricardo III' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Editar' })).toHaveAttribute('href', '/eventos/EVE-0001/editar');
  });

  it('evento inexistente mostra não encontrado', async () => {
    simularFetch({});
    renderizarEm('/eventos/EVE-0099', { curador: true });
    expect(await screen.findByText('Evento não encontrado.')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Voltar para a lista' })).toHaveAttribute('href', '/eventos');
  });

  it('criar evento valida, envia POST e abre a ficha', async () => {
    const novo = { id: 'EVE-0005', nome: 'Paz de Picquigny', data: '1475', descricao: null };
    const fetchFalso = simularFetch({
      'POST /api/eventos': { status: 201, corpo: novo },
      'GET /api/eventos/EVE-0005': { corpo: novo },
      'GET /api/relacoes': { corpo: [] }
    });
    const { usuario } = renderizarEm('/eventos/novo', { curador: true });
    expect(screen.getByRole('heading', { level: 2, name: 'Novo evento' })).toBeInTheDocument();
    await usuario.click(screen.getByRole('button', { name: 'Salvar evento' }));
    expect(screen.getByLabelText(/^Nome/)).toHaveAccessibleDescription(expect.stringContaining('é obrigatório'));
    expect(chamadas(fetchFalso, 'POST')).toHaveLength(0);

    await usuario.type(screen.getByLabelText(/^Nome/), 'Paz de Picquigny');
    await usuario.type(screen.getByLabelText('Data'), '1475');
    await usuario.type(screen.getByLabelText('Descrição'), 'Fim');
    expect(screen.getByText('3 / 500')).toBeInTheDocument();
    await usuario.clear(screen.getByLabelText('Descrição'));
    await usuario.click(screen.getByRole('button', { name: 'Salvar evento' }));

    expect(await screen.findByRole('heading', { level: 2, name: 'Paz de Picquigny' })).toBeInTheDocument();
    expect(screen.getByText('Evento criado.')).toBeInTheDocument();
    expect(corpoDe(chamadas(fetchFalso, 'POST')[0])).toEqual({ nome: 'Paz de Picquigny', data: '1475', descricao: null });
  });

  it('editar evento envia PUT e volta para a ficha', async () => {
    let atual = { ...ARMADA };
    const fetchFalso = simularFetch({
      'GET /api/eventos/EVE-0002': () => ({ corpo: atual }),
      'GET /api/relacoes': { corpo: [] },
      'PUT /api/eventos/EVE-0002': (requisicao) => {
        atual = { id: 'EVE-0002', ...requisicao.corpo };
        return { corpo: atual };
      }
    });
    const { usuario } = renderizarEm('/eventos/EVE-0002/editar', { curador: true });
    expect(await screen.findByRole('heading', { level: 2, name: 'Editar Derrota da Armada Espanhola' })).toBeInTheDocument();
    expect(screen.getByLabelText('Data')).toHaveValue('1588');
    await usuario.clear(screen.getByLabelText('Data'));
    await usuario.type(screen.getByLabelText('Data'), 'agosto de 1588');
    await usuario.click(screen.getByRole('button', { name: 'Salvar alterações' }));

    expect(await screen.findByRole('heading', { level: 2, name: 'Derrota da Armada Espanhola' })).toBeInTheDocument();
    expect(screen.getByText('Evento atualizado.')).toBeInTheDocument();
    expect(screen.getByText('agosto de 1588')).toBeInTheDocument();
    expect(corpoDe(chamadas(fetchFalso, 'PUT')[0])).toEqual({
      nome: 'Derrota da Armada Espanhola', data: 'agosto de 1588', descricao: null
    });
  });

  it('excluir evento confirma, chama DELETE e volta para a lista', async () => {
    const acervo = [BOSWORTH, ARMADA];
    const fetchFalso = simularFetch({
      'GET /api/eventos': () => ({ corpo: [...acervo] }),
      'GET /api/eventos/EVE-0001': { corpo: BOSWORTH },
      'GET /api/relacoes': { corpo: [] },
      'DELETE /api/eventos/EVE-0001': () => {
        acervo.splice(0, 1);
        return { status: 204 };
      }
    });
    const { usuario } = renderizarEm('/eventos/EVE-0001', { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Excluir' }));
    const dialogo = screen.getByRole('dialog', { name: 'Excluir Batalha de Bosworth?' });
    expect(dialogo).toHaveTextContent('As relações ligadas a ele também serão apagadas.');
    await usuario.click(within(dialogo).getByRole('button', { name: 'Excluir' }));

    expect(await screen.findByRole('heading', { level: 2, name: 'Eventos' })).toBeInTheDocument();
    expect(screen.getByText('Evento excluído.')).toBeInTheDocument();
    expect(await screen.findByRole('link', { name: 'Derrota da Armada Espanhola' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Batalha de Bosworth' })).not.toBeInTheDocument();
    expect(chamadas(fetchFalso, 'DELETE')).toHaveLength(1);
  });
});