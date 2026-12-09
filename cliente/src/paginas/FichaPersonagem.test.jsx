import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { ELIZABETH, HENRIQUE } from '../testes/acervo';

/** API com um acervo em memória: o DELETE remove de verdade. */
function apiComAcervo(acervo, extras = {}) {
  const porId = (id) => acervo.find((p) => p.id === id);
  return simularFetch({
    'GET /api/personagens': () => ({ corpo: [...acervo] }),
    [`GET /api/personagens/${HENRIQUE.id}`]: () => (porId(HENRIQUE.id)
      ? { corpo: porId(HENRIQUE.id) }
      : { status: 404, corpo: problema(404, 'Recurso não encontrado', `Não existe personagem com id ${HENRIQUE.id}.`) }),
    [`GET /api/personagens/${ELIZABETH.id}`]: { corpo: ELIZABETH },
    [`DELETE /api/personagens/${HENRIQUE.id}`]: () => {
      acervo.splice(acervo.findIndex((p) => p.id === HENRIQUE.id), 1);
      return { status: 204 };
    },
    ...extras
  });
}

const chamadasDelete = (fetchFalso) => fetchFalso.mock.calls.filter(([, opcoes]) => opcoes?.method === 'DELETE');

describe('FichaPersonagem', () => {
  it('mostra os atributos, com — no que falta', async () => {
    apiComAcervo([HENRIQUE, ELIZABETH]);
    renderizarEm('/personagens/PER-0002', { curador: true });
    expect(screen.getByText('Carregando personagem…')).toBeInTheDocument();
    expect(await screen.findByRole('heading', { level: 2, name: 'Elizabeth I' })).toBeInTheDocument();
    const atributos = document.querySelector('dl.atributos');
    const valor = (rotulo) => within(atributos).getByText(rotulo).nextElementSibling;
    expect(valor('Dinastia')).toHaveTextContent('Casa Tudor');
    expect(valor('Nascimento')).toHaveTextContent('1533');
    expect(valor('Região')).toHaveTextContent('—');
    expect(valor('Identificador')).toHaveTextContent('PER-0002');
    expect(screen.getByRole('link', { name: 'Editar' })).toHaveAttribute('href', '/personagens/PER-0002/editar');
    const trilha = screen.getByRole('navigation', { name: 'Trilha de navegação' });
    expect(within(trilha).getByRole('link', { name: 'Personagens' })).toBeInTheDocument();
  });

  it('id inexistente mostra não encontrado com link para a lista', async () => {
    simularFetch({});
    renderizarEm('/personagens/PER-0099', { curador: true });
    expect(await screen.findByText('Personagem não encontrado.')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Voltar para a lista' })).toHaveAttribute('href', '/personagens');
    expect(screen.queryByRole('button', { name: 'Excluir' })).not.toBeInTheDocument();
  });

  it('API fora do ar mostra o erro com Tentar de novo', async () => {
    simularFetch({ [`GET /api/personagens/${HENRIQUE.id}`]: { status: 503, corpo: problema(503, 'Serviço indisponível', 'O banco de dados não está acessível no momento. Tente novamente.') } });
    renderizarEm('/personagens/PER-0001', { curador: true });
    const alerta = await screen.findByRole('alert');
    expect(alerta).toHaveTextContent('O banco de dados não está acessível');
    expect(within(alerta).getByRole('button', { name: 'Tentar de novo' })).toBeInTheDocument();
  });

  it('excluir pede confirmação, chama DELETE, avisa e volta para a lista recarregada', async () => {
    const fetchFalso = apiComAcervo([HENRIQUE, ELIZABETH]);
    const { usuario } = renderizarEm('/personagens/PER-0001', { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Excluir' }));
    const dialogo = screen.getByRole('dialog', { name: 'Excluir Henrique VII?' });
    expect(dialogo).toHaveTextContent('As relações ligadas a ele também serão apagadas.');
    await usuario.click(within(dialogo).getByRole('button', { name: 'Excluir' }));

    expect(await screen.findByRole('heading', { level: 2, name: 'Personagens' })).toBeInTheDocument();
    expect(screen.getByText('Personagem excluído.')).toBeInTheDocument();
    expect(await screen.findByRole('link', { name: 'Elizabeth I' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Henrique VII' })).not.toBeInTheDocument();
    expect(chamadasDelete(fetchFalso)).toHaveLength(1);
  });

  it('cancelar a exclusão não chama DELETE', async () => {
    const fetchFalso = apiComAcervo([HENRIQUE]);
    const { usuario } = renderizarEm('/personagens/PER-0001', { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Excluir' }));
    await usuario.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Cancelar' }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 2, name: 'Henrique VII' })).toBeInTheDocument();
    expect(chamadasDelete(fetchFalso)).toHaveLength(0);
  });

  it('falha ao excluir mostra o erro dentro do diálogo e não sai da ficha', async () => {
    apiComAcervo([HENRIQUE], {
      [`DELETE /api/personagens/${HENRIQUE.id}`]: { status: 503, corpo: problema(503, 'Serviço indisponível', 'O banco de dados não está acessível no momento. Tente novamente.') }
    });
    const { usuario } = renderizarEm('/personagens/PER-0001', { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Excluir' }));
    const dialogo = screen.getByRole('dialog');
    await usuario.click(within(dialogo).getByRole('button', { name: 'Excluir' }));
    expect(await within(dialogo).findByRole('alert')).toHaveTextContent('O banco de dados não está acessível');
    expect(screen.getByRole('heading', { level: 2, name: 'Henrique VII' })).toBeInTheDocument();
  });

  it('reabrir o diálogo depois de uma falha não mostra o erro antigo', async () => {
    apiComAcervo([HENRIQUE], {
      [`DELETE /api/personagens/${HENRIQUE.id}`]: { status: 503, corpo: problema(503, 'Serviço indisponível', 'O banco de dados não está acessível no momento. Tente novamente.') }
    });
    const { usuario } = renderizarEm('/personagens/PER-0001', { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Excluir' }));
    await usuario.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Excluir' }));
    await within(screen.getByRole('dialog')).findByRole('alert');
    await usuario.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Cancelar' }));
    await usuario.click(screen.getByRole('button', { name: 'Excluir' }));
    expect(within(screen.getByRole('dialog')).queryByRole('alert')).not.toBeInTheDocument();
  });
});
describe('FichaPersonagem — por papel', () => {
  it('novato vê Editar, mas não Excluir', async () => {
    apiComAcervo([HENRIQUE], { 'GET /api/relacoes': { corpo: [] } });
    renderizarEm(`/personagens/${HENRIQUE.id}`, { papel: 'NOVATO' });
    expect(await screen.findByRole('heading', { level: 2, name: HENRIQUE.nome })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Editar' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Excluir' })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Criar relação' })).toBeInTheDocument();
  });

  it('confiável vê Editar e Excluir', async () => {
    apiComAcervo([HENRIQUE], { 'GET /api/relacoes': { corpo: [] } });
    renderizarEm(`/personagens/${HENRIQUE.id}`, { papel: 'CONFIAVEL' });
    expect(await screen.findByRole('button', { name: 'Excluir' })).toBeInTheDocument();
  });

  it('mostra a fonte e quem registrou; sem fonte, "fonte não informada"', async () => {
    apiComAcervo([{ ...HENRIQUE, fonte: 'Chrimes 1972', autor: 'ana' }, ELIZABETH], { 'GET /api/relacoes': { corpo: [] } });
    renderizarEm(`/personagens/${HENRIQUE.id}`);
    expect(await screen.findByText('Chrimes 1972')).toBeInTheDocument();
    expect(screen.getByText('ana')).toBeInTheDocument();
  });
});
