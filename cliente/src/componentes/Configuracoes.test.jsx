import { screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { GRAFO_DE_TESTE } from '../testes/acervo';

const MODELOS = [
  { id: 'claude-haiku-5-5', nome: 'Claude Haiku 5.5', custoEstimadoUsd: 0.0007 },
  { id: 'claude-sonnet-5-5', nome: 'Claude Sonnet 5.5', custoEstimadoUsd: 0.014 },
  { id: 'claude-opus-5-5', nome: 'Claude Opus 5.5', custoEstimadoUsd: 0.028 }
];
const CONFIGURACAO = {
  auditoriaAutomatica: false, modelo: 'claude-haiku-5-5', limiteDiario: 100, usadasHoje: 7,
  alteradoPor: null, alteradoEm: null, modelos: MODELOS
};

function api(extras = {}) {
  return simularFetch({
    'GET /api/grafo': { corpo: GRAFO_DE_TESTE },
    'GET /api/configuracoes': { corpo: CONFIGURACAO },
    'PUT /api/configuracoes': ({ corpo }) => ({
      corpo: { ...CONFIGURACAO, ...corpo, alteradoPor: 'curador', alteradoEm: '2026-12-11T17:32:00Z' }
    }),
    ...extras
  });
}

const chamadas = (falso, metodo, fim) => falso.mock.calls.filter(([url, op]) => op?.method === metodo && url.endsWith(fim));

describe('Configurações', () => {
  it('mostra os valores e o uso de hoje', async () => {
    api();
    renderizarEm('/painel?aba=configuracoes', { curador: true });
    expect(await screen.findByRole('checkbox', { name: 'Auditoria automática' })).not.toBeChecked();
    expect(screen.getByRole('radio', { name: /Claude Haiku 5\.5/ })).toBeChecked();
    expect(screen.getByRole('radio', { name: /Claude Opus 5\.5 — ~US\$ 0,028 por auditoria \(estimativa\)/ }))
      .not.toBeChecked();
    expect(screen.getByRole('spinbutton', { name: 'Limite diário de auditorias automáticas' })).toHaveValue(100);
    expect(screen.getByText('Hoje: 7 de 100')).toBeInTheDocument();
    expect(screen.getByText('Ainda não alterado.')).toBeInTheDocument();
  });

  it('salva e avisa', async () => {
    const falso = api();
    const { usuario } = renderizarEm('/painel?aba=configuracoes', { curador: true });
    await usuario.click(await screen.findByRole('checkbox', { name: 'Auditoria automática' }));
    await usuario.click(screen.getByRole('radio', { name: /Claude Opus 5\.5/ }));
    const limite = screen.getByRole('spinbutton', { name: 'Limite diário de auditorias automáticas' });
    await usuario.clear(limite);
    await usuario.type(limite, '30');
    await usuario.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(await screen.findByText('Configurações salvas.')).toBeInTheDocument();
    expect(JSON.parse(chamadas(falso, 'PUT', '/api/configuracoes')[0][1].body))
      .toEqual({ auditoriaAutomatica: true, modelo: 'claude-opus-5-5', limiteDiario: 30 });
  });

  it('mostra o erro de campo', async () => {
    api({
      'PUT /api/configuracoes': {
        status: 400,
        corpo: { ...problema(400, 'Dados inválidos', 'A requisição tem 1 campo(s) inválido(s).'),
          erros: [{ campo: 'limiteDiario', mensagem: 'deve estar entre 1 e 10000' }] }
      }
    });
    const { usuario } = renderizarEm('/painel?aba=configuracoes', { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Salvar' }));
    expect(await screen.findByText('deve estar entre 1 e 10000')).toBeInTheDocument();
  });

  it('testa a credencial', async () => {
    api({
      'POST /api/configuracoes/credencial/teste': {
        corpo: { estado: 'SEM_CREDENCIAL', mensagem: 'Nenhuma credencial do Claude nesta máquina.' }
      }
    });
    const { usuario } = renderizarEm('/painel?aba=configuracoes', { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Testar credencial' }));
    expect(await screen.findByRole('status', { name: 'Resultado do teste da credencial' })).toHaveTextContent('Nenhuma credencial do Claude nesta máquina.');
  });

  it('a aba não aparece para quem não é curador', async () => {
    api();
    renderizarEm('/painel?aba=configuracoes', { papel: 'NOVATO' });
    expect(await screen.findByRole('heading', { name: 'Painel do Curador' })).toBeInTheDocument();
    expect(screen.queryByRole('tab', { name: 'Configurações' })).not.toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Configurações' })).not.toBeInTheDocument();
  });
});
