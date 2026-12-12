import { screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { GRAFO_DE_TESTE } from '../testes/acervo';

const CONFIGURACAO = {
  auditoriaAutomatica: false, modelo: 'claude-sonnet-5-5', limiteDiario: 100, usadasHoje: 0,
  alteradoPor: null, alteradoEm: null,
  modelos: [{ id: 'claude-sonnet-5-5', nome: 'Claude Sonnet 5.5', custoEstimadoUsd: 0.014 }]
};
const ROTA = 'POST /api/apresentacao/reiniciar';
const ESCONDIDO = '/painel?aba=configuracoes&ensaio';

const api = (reinicio) => simularFetch({
  'GET /api/grafo': { corpo: GRAFO_DE_TESTE },
  'GET /api/configuracoes': { corpo: CONFIGURACAO },
  [ROTA]: reinicio
});
const pedidos = (falso) => falso.mock.calls.filter(([url]) => url.endsWith('/apresentacao/reiniciar'));

describe('Reiniciar apresentação', () => {
  it('não aparece na aba Configurações normal', async () => {
    api({ corpo: { parecerDaFalsa: 'CONTRADITO' } });
    renderizarEm('/painel?aba=configuracoes', { curador: true });
    expect(await screen.findByRole('button', { name: 'Testar credencial' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Voltar ao ponto de apresentar' })).not.toBeInTheDocument();
  });

  it('pede confirmação antes; cancelar não faz nada', async () => {
    const falso = api({ corpo: { parecerDaFalsa: 'CONTRADITO' } });
    const { usuario } = renderizarEm(ESCONDIDO, { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Voltar ao ponto de apresentar' }));
    expect(pedidos(falso)).toHaveLength(0);
    await usuario.click(screen.getByRole('button', { name: 'Cancelar' }));
    expect(screen.getByRole('button', { name: 'Voltar ao ponto de apresentar' })).toBeInTheDocument();
    expect(pedidos(falso)).toHaveLength(0);
  });

  it('confirmado, reinicia e avisa que está pronto', async () => {
    const falso = api({ corpo: { parecerDaFalsa: 'CONTRADITO' } });
    const { usuario } = renderizarEm(ESCONDIDO, { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Voltar ao ponto de apresentar' }));
    await usuario.click(screen.getByRole('button', { name: 'Sim, voltar' }));
    expect(await screen.findByText('Tudo pronto para apresentar.')).toBeInTheDocument();
    expect(pedidos(falso)).toHaveLength(1);
  });

  it('avisa quando a proposta falsa está sem o parecer Contradito', async () => {
    api({ corpo: { parecerDaFalsa: 'INDISPONIVEL' } });
    const { usuario } = renderizarEm(ESCONDIDO, { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Voltar ao ponto de apresentar' }));
    await usuario.click(screen.getByRole('button', { name: 'Sim, voltar' }));
    expect(await screen.findByText(/a proposta falsa está sem o parecer “Contradito”/)).toBeInTheDocument();
  });

  it('mostra o erro do servidor', async () => {
    api({ status: 409, corpo: problema(409, 'Conflito', 'Não achei os dados da apresentação.') });
    const { usuario } = renderizarEm(ESCONDIDO, { curador: true });
    await usuario.click(await screen.findByRole('button', { name: 'Voltar ao ponto de apresentar' }));
    await usuario.click(screen.getByRole('button', { name: 'Sim, voltar' }));
    expect(await screen.findByText(/Não achei os dados da apresentação/)).toBeInTheDocument();
  });
});
