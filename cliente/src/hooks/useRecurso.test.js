import { act, renderHook, waitFor } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { useRecurso } from './useRecurso';
import { ErroDaApi } from '../api/cliente';

/** Promessa que o teste resolve na hora que quiser. */
function adiada() {
  let resolver;
  let rejeitar;
  const promessa = new Promise((res, rej) => { resolver = res; rejeitar = rej; });
  return { promessa, resolver, rejeitar };
}

describe('useRecurso', () => {
  it('começa carregando e entrega os dados', async () => {
    const { result } = renderHook(() => useRecurso(() => Promise.resolve(['Henrique VII']), []));
    expect(result.current).toMatchObject({ carregando: true, dados: null, erro: null });
    await waitFor(() => expect(result.current.carregando).toBe(false));
    expect(result.current.dados).toEqual(['Henrique VII']);
  });

  it('entrega o erro quando a carga falha', async () => {
    const erro = new ErroDaApi('A API caiu.', 503);
    const { result } = renderHook(() => useRecurso(() => Promise.reject(erro), []));
    await waitFor(() => expect(result.current.carregando).toBe(false));
    expect(result.current.dados).toBeNull();
    expect(result.current.erro.mensagem).toBe('A API caiu.');
  });

  it('recarregar chama de novo e atualiza os dados', async () => {
    const carregar = vi.fn().mockResolvedValueOnce(['A']).mockResolvedValueOnce(['A', 'B']);
    const { result } = renderHook(() => useRecurso(carregar, []));
    await waitFor(() => expect(result.current.dados).toEqual(['A']));
    act(() => result.current.recarregar());
    await waitFor(() => expect(result.current.dados).toEqual(['A', 'B']));
    expect(carregar).toHaveBeenCalledTimes(2);
  });

  it('recarregar depois de um erro limpa o erro', async () => {
    const carregar = vi.fn().mockRejectedValueOnce(new ErroDaApi('falhou')).mockResolvedValueOnce(['A']);
    const { result } = renderHook(() => useRecurso(carregar, []));
    await waitFor(() => expect(result.current.erro).not.toBeNull());
    act(() => result.current.recarregar());
    await waitFor(() => expect(result.current.dados).toEqual(['A']));
    expect(result.current.erro).toBeNull();
  });

  it('ignora a resposta atrasada de dependências antigas', async () => {
    const respostas = { A: adiada(), B: adiada() };
    const { result, rerender } = renderHook(({ id }) => useRecurso(() => respostas[id].promessa, [id]), {
      initialProps: { id: 'A' }
    });
    rerender({ id: 'B' });
    await act(async () => respostas.B.resolver('ficha de B'));
    await act(async () => respostas.A.resolver('ficha de A'));
    expect(result.current.dados).toBe('ficha de B');
    expect(result.current.carregando).toBe(false);
  });

  it('nenhum render mostra os dados de A com o id de B', async () => {
    const respostas = { A: Promise.resolve('ficha de A'), B: new Promise(() => {}) };
    const vistos = [];
    const { rerender } = renderHook(({ id }) => {
      const recurso = useRecurso(() => respostas[id], [id]);
      vistos.push({ id, dados: recurso.dados, carregando: recurso.carregando });
      return recurso;
    }, { initialProps: { id: 'A' } });
    await waitFor(() => expect(vistos.at(-1).dados).toBe('ficha de A'));
    rerender({ id: 'B' });
    const deB = vistos.filter((visto) => visto.id === 'B');
    expect(deB.length).toBeGreaterThan(0);
    expect(deB.every((visto) => visto.dados === null && visto.carregando)).toBe(true);
  });
});