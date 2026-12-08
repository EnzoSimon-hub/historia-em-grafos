import { act, renderHook } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { useEnvio } from './useEnvio';
import { ErroDaApi } from '../api/cliente';

describe('useEnvio', () => {
  it('marca enviando durante a ação e devolve o resultado', async () => {
    let terminar;
    const acao = vi.fn(() => new Promise((resolver) => { terminar = resolver; }));
    const { result } = renderHook(() => useEnvio(acao));
    let promessa;
    act(() => { promessa = result.current.enviar('PER-0001'); });
    expect(result.current.enviando).toBe(true);
    expect(acao).toHaveBeenCalledWith('PER-0001');
    let devolvido;
    await act(async () => { terminar({ id: 'PER-0001' }); devolvido = await promessa; });
    expect(devolvido).toEqual({ id: 'PER-0001' });
    expect(result.current.enviando).toBe(false);
  });

  it('em 400 expõe errosDeCampo e resolve undefined', async () => {
    const erro = new ErroDaApi('Há campos inválidos.', 400, { nome: 'é obrigatório' });
    const { result } = renderHook(() => useEnvio(() => Promise.reject(erro)));
    let devolvido = 'não mudou';
    await act(async () => { devolvido = await result.current.enviar(); });
    expect(devolvido).toBeUndefined();
    expect(result.current.erro).toBe(erro);
    expect(result.current.errosDeCampo).toEqual({ nome: 'é obrigatório' });
    expect(result.current.enviando).toBe(false);
  });

  it('um envio bem-sucedido limpa o erro anterior', async () => {
    const acao = vi.fn()
      .mockRejectedValueOnce(new ErroDaApi('x', 400, { nome: 'é obrigatório' }))
      .mockResolvedValueOnce({ ok: true });
    const { result } = renderHook(() => useEnvio(acao));
    await act(async () => { await result.current.enviar(); });
    await act(async () => { await result.current.enviar(); });
    expect(result.current.erro).toBeNull();
    expect(result.current.errosDeCampo).toEqual({});
  });

  it('limpar() apaga o erro de um envio anterior', async () => {
    const { result } = renderHook(() => useEnvio(() => Promise.reject(new ErroDaApi('x', 400, { nome: 'é obrigatório' }))));
    await act(async () => { await result.current.enviar(); });
    act(() => { result.current.limpar(); });
    expect(result.current.erro).toBeNull();
    expect(result.current.errosDeCampo).toEqual({});
  });

  it('ignora segundo enviar enquanto o primeiro não terminou', async () => {
    let terminar;
    const acao = vi.fn(() => new Promise((resolver) => { terminar = resolver; }));
    const { result } = renderHook(() => useEnvio(acao));
    let primeira;
    let segunda;
    act(() => {
      primeira = result.current.enviar();
      segunda = result.current.enviar();
    });
    await act(async () => { terminar('ok'); await primeira; });
    expect(acao).toHaveBeenCalledTimes(1);
    await expect(segunda).resolves.toBeUndefined();
  });
});