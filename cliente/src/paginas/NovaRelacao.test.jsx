import { screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { renderizarEm } from '../testes/renderizar';
import { problema, simularFetch } from '../testes/fetchFalso';
import { GRAFO_DE_TESTE, HENRIQUE, TIPOS_DO_CATALOGO } from '../testes/acervo';

function api(extras = {}) {
  return simularFetch({
    'GET /api/relacoes/tipos': { corpo: TIPOS_DO_CATALOGO },
    'GET /api/grafo': { corpo: GRAFO_DE_TESTE },
    'PUT /api/relacoes': ({ corpo }) => ({ status: 201, corpo }),
    [`GET /api/personagens/${HENRIQUE.id}`]: { corpo: HENRIQUE },
    'GET /api/relacoes': { corpo: [] },
    ...extras
  });
}

const campo = (rotulo) => screen.getByLabelText(new RegExp(`^${rotulo}`));
const opcoes = (select) => within(select).getAllByRole('option').map((o) => o.textContent).filter((t) => !t.startsWith('—'));

async function abrir(caminho) {
  const tela = renderizarEm(caminho, { curador: true });
  await screen.findByRole('heading', { level: 2, name: 'Nova relação' });
  await waitFor(() => expect(within(campo('Origem')).getAllByRole('option').length).toBeGreaterThan(1));
  return tela;
}

describe('NovaRelacao', () => {
  it('?origem= pré-seleciona a origem e o tipo só oferece o que ela permite', async () => {
    api();
    await abrir('/relacoes/nova?origem=PER-0001');
    expect(campo('Origem')).toHaveValue('PER-0001');
    expect(opcoes(campo('Tipo'))).toEqual([
      'PAI_DE', 'LUTOU_CONTRA', 'ALIOU_SE_COM', 'GOVERNOU', 'NASCEU_EM', 'MORREU_EM', 'VIVEU_EM', 'PARTICIPOU_DA'
    ]);
  });

  it('o destino lista só a espécie aceita pelo tipo, nunca a própria origem', async () => {
    api();
    const { usuario } = await abrir('/relacoes/nova?origem=PER-0001');
    await usuario.selectOptions(campo('Tipo'), 'NASCEU_EM');
    expect(opcoes(campo('Destino'))).toEqual(['Inglaterra', 'York']);
    await usuario.selectOptions(campo('Tipo'), 'PAI_DE');
    expect(opcoes(campo('Destino'))).toEqual(['Elizabeth I', 'Ricardo III']);
  });

  it('enviar vazio mostra os obrigatórios e não chama a API', async () => {
    const falso = api();
    const { usuario } = await abrir('/relacoes/nova');
    await usuario.click(screen.getByRole('button', { name: 'Salvar relação' }));
    for (const rotulo of ['Origem', 'Tipo', 'Destino']) {
      expect(campo(rotulo)).toHaveAccessibleDescription(expect.stringContaining('é obrigatório'));
    }
    expect(falso.mock.calls.some(([, op]) => op?.method === 'PUT')).toBe(false);
  });

  it('trocar a origem para uma espécie que não aceita o tipo limpa tipo e destino', async () => {
    api();
    const { usuario } = await abrir('/relacoes/nova?origem=PER-0001');
    await usuario.selectOptions(campo('Tipo'), 'NASCEU_EM');
    await usuario.selectOptions(campo('Destino'), 'LOC-0002');
    await usuario.selectOptions(campo('Origem'), 'EVE-0001');
    expect(campo('Tipo')).toHaveValue('');
    expect(campo('Destino')).toHaveValue('');
    expect(opcoes(campo('Tipo'))).toEqual(['CAUSOU', 'PRECEDEU', 'INSPIROU', 'REVERTEU']);
  });

  it('?origem= com id inexistente deixa a origem vazia, sem erro', async () => {
    api();
    await abrir('/relacoes/nova?origem=XXX-9999');
    expect(campo('Origem')).toHaveValue('');
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('salva: PUT com origem, tipo, destino e descrição; avisa e abre a ficha da origem', async () => {
    const falso = api();
    const { usuario } = await abrir('/relacoes/nova?origem=PER-0001');
    await usuario.selectOptions(campo('Tipo'), 'GOVERNOU');
    await usuario.selectOptions(campo('Destino'), 'LOC-0001');
    await usuario.type(campo('Descrição'), 'Coroado em 1485.');
    expect(screen.getByText('16 / 300')).toBeInTheDocument();
    await usuario.click(screen.getByRole('button', { name: 'Salvar relação' }));
    expect(await screen.findByRole('heading', { level: 2, name: 'Henrique VII' })).toBeInTheDocument();
    expect(screen.getByText('Relação salva.')).toBeInTheDocument();
    const [, opcoesPut] = falso.mock.calls.find(([, op]) => op?.method === 'PUT');
    expect(JSON.parse(opcoesPut.body)).toEqual({ origem: 'PER-0001', tipo: 'GOVERNOU', destino: 'LOC-0001', descricao: 'Coroado em 1485.' });
  });

  it('400 da API aparece no campo indicado', async () => {
    api({
      'PUT /api/relacoes': {
        status: 400,
        corpo: problema(400, 'Dados inválidos', 'Há campos inválidos.', {
          erros: [{ campo: 'tipo', mensagem: 'GOVERNOU liga Personagem → Personagem ou Personagem → Local, não Evento → Local' }]
        })
      }
    });
    const { usuario } = await abrir('/relacoes/nova?origem=PER-0001');
    await usuario.selectOptions(campo('Tipo'), 'GOVERNOU');
    await usuario.selectOptions(campo('Destino'), 'LOC-0001');
    await usuario.click(screen.getByRole('button', { name: 'Salvar relação' }));
    await waitFor(() => expect(campo('Tipo')).toHaveAccessibleDescription(expect.stringContaining('não Evento → Local')));
  });

  it('visitante vê a janela de login em vez do formulário', async () => {
    api();
    renderizarEm('/relacoes/nova');
    expect(screen.getByRole('dialog', { name: 'Entrar' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { level: 2, name: 'Nova relação' })).not.toBeInTheDocument();
  });
});

describe('NovaRelacao — novato', () => {
  it('envia a relação para revisão como VINCULAR_RELACAO', async () => {
    const falso = api({
      'POST /api/contribuicoes': { status: 201, corpo: { id: 'CON-0001', operacao: 'VINCULAR_RELACAO', estado: 'PENDENTE' } },
      'GET /api/contribuicoes': { corpo: [] }
    });
    const { usuario } = renderizarEm('/relacoes/nova?origem=PER-0001', { papel: 'NOVATO' });
    await screen.findByRole('heading', { level: 2, name: 'Nova relação' });
    await waitFor(() => expect(within(campo('Origem')).getAllByRole('option').length).toBeGreaterThan(1));
    await usuario.selectOptions(campo('Tipo'), 'PAI_DE');
    await usuario.selectOptions(campo('Destino'), 'PER-0002');
    await usuario.type(campo('Fonte'), 'Starkey 2008');
    await usuario.click(screen.getByRole('button', { name: 'Enviar para revisão' }));

    await screen.findByText('Enviado para revisão. Aparece no acervo depois de aprovado.');
    const post = falso.mock.calls.find(([url, op]) => url === '/api/contribuicoes' && op?.method === 'POST');
    expect(JSON.parse(post[1].body)).toEqual({
      operacao: 'VINCULAR_RELACAO', alvo: null,
      dados: { origem: 'PER-0001', tipo: 'PAI_DE', destino: 'PER-0002', descricao: null, fonte: 'Starkey 2008' }
    });
    expect(falso.mock.calls.some(([, op]) => op?.method === 'PUT')).toBe(false);
  });
});
