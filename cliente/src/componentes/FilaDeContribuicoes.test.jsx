import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { GRAFO_DE_TESTE } from '../testes/acervo';

const RELACAO = {
  id: 'CON-0001', operacao: 'VINCULAR_RELACAO', alvo: 'PER-0001|PAI_DE|PER-0002',
  dados: { origem: 'PER-0001', tipo: 'PAI_DE', destino: 'PER-0002', descricao: null, fonte: 'Starkey 2008' },
  fonte: 'Starkey 2008', estado: 'PENDENTE', enviadaPor: 'ana', aprovadasDoAutor: 1, recusadasDoAutor: 0,
  atual: null, criadaEm: '2026-12-09T10:00:00Z',
  parecer: {
    veredito: 'CONFIRMADO', explicacao: 'O Wikidata registra Henrique VII como pai.',
    evidencias: [{ id: 'E1', afirmacao: 'Elizabeth I — pai — Henrique VII', referencia: 'Kindred Britain',
      url: 'https://www.wikidata.org/wiki/Q7207' }],
    entidades: {}, quando: '2026-12-09T10:00:05Z'
  }
};
const EDICAO = {
  id: 'CON-0002', operacao: 'EDITAR_PERSONAGEM', alvo: 'PER-0001',
  dados: { nome: 'Henrique VII', dinastia: 'Casa de Tudor', regiao: 'Inglaterra', nascimento: 1457, morte: 1509, fonte: 'Chrimes' },
  fonte: 'Chrimes', estado: 'PENDENTE', enviadaPor: 'bia', aprovadasDoAutor: 0, recusadasDoAutor: 2,
  atual: { id: 'PER-0001', nome: 'Henrique VII', dinastia: 'Tudor', regiao: 'Inglaterra', nascimento: 1457, morte: 1509 },
  criadaEm: '2026-12-09T11:00:00Z', parecer: null
};

function api(pendentes, extras = {}) {
  const fila = [...pendentes];
  const falso = simularFetch({
    'GET /api/grafo': { corpo: GRAFO_DE_TESTE },
    'GET /api/contribuicoes': () => ({ corpo: [...fila] }),
    'POST /api/contribuicoes/CON-0001/aprovar': () => {
      fila.splice(fila.findIndex((c) => c.id === 'CON-0001'), 1);
      return { corpo: { ...RELACAO, estado: 'APROVADA' } };
    },
    'POST /api/contribuicoes/CON-0001/recusar': ({ corpo }) => ({ corpo: { ...RELACAO, estado: 'RECUSADA', motivo: corpo.motivo } }),
    ...extras
  });
  return falso;
}

const posts = (falso, fim) => falso.mock.calls.filter(([url, op]) => op?.method === 'POST' && url.endsWith(fim));

describe('Fila de contribuições', () => {
  it('mostra o item com o parecer da IA e a evidência com link; aprovar tira da fila', async () => {
    const falso = api([RELACAO]);
    const { usuario } = renderizarEm('/painel?aba=fila', { curador: true });

    const item = (await screen.findByText('Nova relação: Henrique VII —PAI_DE→ Elizabeth I')).closest('article');
    expect(within(item).getByText('ana (1 aprovada, 0 recusadas)')).toBeInTheDocument();
    expect(within(item).getByText('Confirmado pelo Wikidata')).toBeInTheDocument();
    expect(within(item).getByRole('link', { name: 'Elizabeth I — pai — Henrique VII' }))
      .toHaveAttribute('href', 'https://www.wikidata.org/wiki/Q7207');
    expect(within(item).getByText('Starkey 2008')).toBeInTheDocument();

    await usuario.click(within(item).getByRole('button', { name: 'Aprovar' }));
    expect(await screen.findByText('Contribuição aprovada e publicada.')).toBeInTheDocument();
    expect(posts(falso, '/CON-0001/aprovar')).toHaveLength(1);
    expect(await screen.findByText('Nada esperando revisão.')).toBeInTheDocument();
  });

  it('recusar pede motivo: sem motivo não envia, com motivo envia', async () => {
    const falso = api([RELACAO]);
    const { usuario } = renderizarEm('/painel?aba=fila', { curador: true });
    const item = (await screen.findByText(/^Nova relação:/)).closest('article');

    await usuario.click(within(item).getByRole('button', { name: 'Recusar' }));
    await usuario.click(within(item).getByRole('button', { name: 'Confirmar recusa' }));
    expect(within(item).getByLabelText(/Motivo da recusa/)).toHaveAccessibleDescription(expect.stringContaining('é obrigatório'));
    expect(posts(falso, '/recusar')).toHaveLength(0);

    await usuario.type(within(item).getByLabelText(/Motivo da recusa/), 'fonte fraca');
    await usuario.click(within(item).getByRole('button', { name: 'Confirmar recusa' }));
    expect(await screen.findByText('Contribuição recusada.')).toBeInTheDocument();
    expect(JSON.parse(posts(falso, '/recusar')[0][1].body)).toEqual({ motivo: 'fonte fraca' });
  });

  it('edição mostra antes → depois só nos campos que mudam; sem parecer = auditando', async () => {
    api([EDICAO]);
    renderizarEm('/painel?aba=fila', { curador: true });
    const item = (await screen.findByText('Edição de personagem: Henrique VII')).closest('article');
    expect(within(item).getByText('Dinastia: Tudor → Casa de Tudor')).toBeInTheDocument();
    expect(within(item).queryByText(/Região:/)).not.toBeInTheDocument();
    expect(within(item).getByText('Auditando…')).toBeInTheDocument();
    expect(within(item).getByText('bia (0 aprovadas, 2 recusadas)')).toBeInTheDocument();
  });

  it('erro ao aprovar (alvo sumiu) aparece no item, que continua na fila', async () => {
    api([RELACAO], {
      'POST /api/contribuicoes/CON-0001/aprovar': {
        status: 404, corpo: problema(404, 'Recurso não encontrado', 'Não existe personagem com id PER-0002.')
      }
    });
    const { usuario } = renderizarEm('/painel?aba=fila', { curador: true });
    const item = (await screen.findByText(/^Nova relação:/)).closest('article');
    await usuario.click(within(item).getByRole('button', { name: 'Aprovar' }));
    expect(await within(item).findByText('Não existe personagem com id PER-0002.')).toBeInTheDocument();
  });

  it('novato no painel não vê as abas Fila e Pessoas', async () => {
    api([]);
    renderizarEm('/painel?aba=fila', { papel: 'NOVATO' });
    expect(await screen.findByRole('heading', { level: 2, name: 'Painel do Curador' })).toBeInTheDocument();
    expect(screen.queryByRole('tab', { name: /Fila/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('tab', { name: 'Pessoas' })).not.toBeInTheDocument();
  });
});

describe('Fila de contribuições — auditar de novo', () => {
  it('a API responde 202 sem parecer; o item volta a "Auditando…" até o novo parecer chegar', async () => {
    const fila = [RELACAO];
    const falso = api([], {
      'GET /api/contribuicoes': () => ({ corpo: [...fila] }),
      'POST /api/contribuicoes/CON-0001/auditar': () => {
        fila[0] = { ...RELACAO, parecer: null };
        return { status: 202, corpo: fila[0] };
      }
    });
    const { usuario } = renderizarEm('/painel?aba=fila', { curador: true });
    const item = (await screen.findByText('Nova relação: Henrique VII —PAI_DE→ Elizabeth I')).closest('article');

    await usuario.click(within(item).getByRole('button', { name: 'Auditar de novo' }));
    expect(await screen.findByText('Auditando…')).toBeInTheDocument();
    expect(screen.queryByText('A API demorou demais para responder.')).not.toBeInTheDocument();
    expect(posts(falso, '/CON-0001/auditar')).toHaveLength(1);
  });

  it('mostra o modelo que julgou', async () => {
    api([{ ...RELACAO, parecer: { ...RELACAO.parecer, modelo: 'claude-sonnet-5-5' } }]);
    renderizarEm('/painel?aba=fila', { curador: true });
    expect(await screen.findByText('Julgado por Claude Sonnet 5.5')).toBeInTheDocument();
  });

  it('parecer sem modelo (antigo) não mostra julgado por', async () => {
    api([RELACAO]);
    renderizarEm('/painel?aba=fila', { curador: true });
    expect(await screen.findByText('Confirmado pelo Wikidata')).toBeInTheDocument();
    expect(screen.queryByText(/Julgado por/)).not.toBeInTheDocument();
  });
});
