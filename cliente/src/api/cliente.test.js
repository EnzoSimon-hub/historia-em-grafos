import { afterEach, describe, expect, it, vi } from 'vitest';
import { ErroDaApi, ligarSessao, requisitar } from './cliente';
import { problema, simularFetch } from '../testes/fetchFalso';

const API_INACESSIVEL = 'Não foi possível falar com a API. Confira se ela está ligada (porta 8080).';

afterEach(() => {
  vi.useRealTimers();
});

describe('requisitar', () => {
  it('devolve o JSON da resposta 200', async () => {
    simularFetch({ 'GET /api/personagens': { corpo: [{ id: 'PER-0001' }] } });
    await expect(requisitar('/personagens')).resolves.toEqual([{ id: 'PER-0001' }]);
  });

  it('devolve null no 204', async () => {
    simularFetch({ 'DELETE /api/personagens/PER-0001': { status: 204 } });
    await expect(requisitar('/personagens/PER-0001', { metodo: 'DELETE' })).resolves.toBeNull();
  });

  it('envia o corpo como JSON com Content-Type', async () => {
    let recebida;
    simularFetch({
      'POST /api/personagens': (requisicao) => {
        recebida = requisicao;
        return { status: 201, corpo: { id: 'PER-0007' } };
      }
    });
    await requisitar('/personagens', { metodo: 'POST', corpo: { nome: 'Ana Bolena' } });
    expect(recebida.corpo).toEqual({ nome: 'Ana Bolena' });
    expect(recebida.cabecalhos['Content-Type']).toBe('application/json');
  });

  it('400 vira ErroDaApi com os campos', async () => {
    simularFetch({
      'POST /api/personagens': {
        status: 400,
        corpo: problema(400, 'Dados inválidos', 'Há campos inválidos.', {
          erros: [{ campo: 'nome', mensagem: 'é obrigatório' }]
        })
      }
    });
    const promessa = requisitar('/personagens', { metodo: 'POST', corpo: {} });
    await expect(promessa).rejects.toBeInstanceOf(ErroDaApi);
    await expect(promessa).rejects.toMatchObject({ status: 400, campos: { nome: 'é obrigatório' } });
  });

  it.each([
    [404, 'Não existe personagem com id PER-0099.'],
    [409, 'O registro conflita com outro já gravado. Tente novamente.'],
    [503, 'O banco de dados não está acessível no momento. Tente novamente.']
  ])('%i usa o detail como mensagem', async (status, detail) => {
    simularFetch({ 'GET /api/personagens/PER-0099': { status, corpo: problema(status, 'Erro', detail) } });
    await expect(requisitar('/personagens/PER-0099')).rejects.toMatchObject({
      status, mensagem: detail, message: detail, campos: {}
    });
  });

  it('fetch rejeitado vira a mensagem de API inacessível', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new TypeError('Failed to fetch'));
    await expect(requisitar('/personagens')).rejects.toMatchObject({ status: null, mensagem: API_INACESSIVEL });
  });

  it.each([500, 502, 504])('%i sem JSON (proxy sem a API) vira a mensagem de API inacessível', async (status) => {
    simularFetch({ 'GET /api/personagens': { status, texto: '' } });
    await expect(requisitar('/personagens')).rejects.toMatchObject({ status, mensagem: API_INACESSIVEL });
  });

  it('outro status sem JSON informa o código', async () => {
    simularFetch({ 'GET /api/personagens': { status: 418, texto: 'bule' } });
    await expect(requisitar('/personagens')).rejects.toMatchObject({
      status: 418, mensagem: 'A API respondeu com erro 418.'
    });
  });

  it('tempo esgotado vira a mensagem de demora', async () => {
    vi.useFakeTimers();
    globalThis.fetch = vi.fn((url, opcoes) => new Promise((resolver, rejeitar) => {
      opcoes.signal.addEventListener('abort', () => rejeitar(new DOMException('cancelado', 'AbortError')));
    }));
    const promessa = requisitar('/personagens');
    const verificacao = expect(promessa).rejects.toMatchObject({
      status: null, mensagem: 'A API demorou demais para responder. Tente novamente.'
    });
    await vi.advanceTimersByTimeAsync(8000);
    await verificacao;
  });
});

describe('sessão do curador', () => {
  let desligar = () => {};
  afterEach(() => desligar());

  it('manda o token quando há sessão', async () => {
    desligar = ligarSessao({ lerToken: () => 'abc', aoRecusar: () => {} });
    const falso = simularFetch({ 'GET /api/personagens': { corpo: [] } });
    await requisitar('/personagens');
    expect(falso.mock.calls[0][1].headers.Authorization).toBe('Bearer abc');
  });

  it('sem sessão não manda Authorization', async () => {
    const falso = simularFetch({ 'POST /api/personagens': { status: 201, corpo: {} } });
    await requisitar('/personagens', { metodo: 'POST', corpo: {} });
    expect(falso.mock.calls[0][1].headers.Authorization).toBeUndefined();
  });

  it('401 numa escrita avisa a sessão com o texto da API', async () => {
    const aoRecusar = vi.fn();
    desligar = ligarSessao({ lerToken: () => 'vencido', aoRecusar });
    simularFetch({
      'PUT /api/personagens/PER-0001': {
        status: 401, corpo: problema(401, 'Não autenticado', 'Sua sessão expirou. Entre de novo.')
      }
    });
    await expect(requisitar('/personagens/PER-0001', { metodo: 'PUT', corpo: {} }))
      .rejects.toMatchObject({ status: 401, mensagem: 'Sua sessão expirou. Entre de novo.' });
    expect(aoRecusar).toHaveBeenCalledWith('Sua sessão expirou. Entre de novo.');
  });

  it('senha errada no login não encerra a sessão', async () => {
    const aoRecusar = vi.fn();
    desligar = ligarSessao({ lerToken: () => null, aoRecusar });
    simularFetch({
      'POST /api/sessao': { status: 401, corpo: problema(401, 'Não autenticado', 'Usuário ou senha incorretos.') }
    });
    await expect(requisitar('/sessao', { metodo: 'POST', corpo: {} })).rejects.toMatchObject({ status: 401 });
    expect(aoRecusar).not.toHaveBeenCalled();
  });
});
