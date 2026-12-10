import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { simularFetch } from '../testes/fetchFalso';

const RECUSADA = {
  id: 'CON-0002', operacao: 'CRIAR_PERSONAGEM', alvo: null, dados: { nome: 'Ana Bolena', fonte: 'blog' },
  fonte: 'blog', estado: 'RECUSADA', motivo: 'sem fonte confiável', criadaEm: '2026-12-09T10:00:00Z',
  parecer: { veredito: 'SEM_DADOS', explicacao: 'O Wikidata não decide.', evidencias: [] }
};
const PENDENTE = {
  id: 'CON-0001', operacao: 'VINCULAR_RELACAO', alvo: 'PER-0001|PAI_DE|PER-0002',
  dados: { origem: 'PER-0001', tipo: 'PAI_DE', destino: 'PER-0002', fonte: 'Starkey' }, fonte: 'Starkey',
  estado: 'PENDENTE', motivo: null, criadaEm: '2026-12-09T09:00:00Z', parecer: null
};

describe('MinhasContribuicoes', () => {
  it('lista as contribuições com estado, motivo da recusa e parecer da IA', async () => {
    simularFetch({ 'GET /api/contribuicoes': { corpo: [PENDENTE, RECUSADA] } });
    renderizarEm('/minhas-contribuicoes', { papel: 'NOVATO' });

    const linhaRecusada = (await screen.findByText('Ana Bolena')).closest('tr');
    expect(within(linhaRecusada).getByText('Recusada')).toBeInTheDocument();
    expect(within(linhaRecusada).getByText('sem fonte confiável')).toBeInTheDocument();
    expect(within(linhaRecusada).getByText('Sem dados')).toBeInTheDocument();

    const linhaPendente = screen.getByText('Esperando revisão').closest('tr');
    expect(within(linhaPendente).getByText('Nova relação')).toBeInTheDocument();
    expect(within(linhaPendente).getByText('auditando…')).toBeInTheDocument();
  });

  it('sem login, pede para entrar', async () => {
    simularFetch({});
    renderizarEm('/minhas-contribuicoes');
    expect(screen.getAllByText('Esta tela é para quem tem conta. Entre para continuar.').length).toBeGreaterThan(0);
  });
});

describe('MinhasContribuicoes — abrir direto pelo endereço', () => {
  it('a primeira consulta já leva o token (F5 não derruba a sessão)', async () => {
    simularFetch({
      'GET /api/contribuicoes': ({ cabecalhos }) => (cabecalhos.Authorization
        ? { corpo: [RECUSADA] }
        : { status: 401, corpo: { type: 'about:blank', title: 'Não autenticado', status: 401, detail: 'Entre para continuar.' } })
    });
    renderizarEm('/minhas-contribuicoes', { papel: 'NOVATO' });
    expect(await screen.findByText('Ana Bolena')).toBeInTheDocument();
    expect(screen.getByText('Ana Lima (novato)')).toBeInTheDocument();
  });
});

it('também no StrictMode (efeitos montados duas vezes, como no modo dev)', async () => {
  simularFetch({
    'GET /api/contribuicoes': ({ cabecalhos }) => (cabecalhos.Authorization
      ? { corpo: [RECUSADA] }
      : { status: 401, corpo: { type: 'about:blank', title: 'Não autenticado', status: 401, detail: 'Entre para continuar.' } })
  });
  renderizarEm('/minhas-contribuicoes', { papel: 'NOVATO', estrito: true });
  expect(await screen.findByText('Ana Bolena')).toBeInTheDocument();
  expect(screen.getByText('Ana Lima (novato)')).toBeInTheDocument();
});
