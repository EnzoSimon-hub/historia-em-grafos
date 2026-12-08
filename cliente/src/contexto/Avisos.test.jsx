import { act, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AvisosProvedor, ListaAvisos, avisosReducer, useAvisos } from './Avisos';

afterEach(() => {
  vi.useRealTimers();
});

describe('avisosReducer', () => {
  it('adiciona e remove', () => {
    const aviso = { id: 1, texto: 'Personagem criado.', tipo: 'sucesso' };
    const comAviso = avisosReducer([], { tipo: 'adicionar', aviso });
    expect(comAviso).toEqual([aviso]);
    expect(avisosReducer(comAviso, { tipo: 'remover', id: 1 })).toEqual([]);
  });
});

function BotaoQueAvisa() {
  const { avisar } = useAvisos();
  return <button type="button" onClick={() => avisar('Personagem criado.')}>avisar</button>;
}

describe('AvisosProvedor', () => {
  it('avisar mostra o texto em ListaAvisos e some após 4000 ms', () => {
    vi.useFakeTimers();
    render(
      <AvisosProvedor>
        <ListaAvisos />
        <BotaoQueAvisa />
      </AvisosProvedor>
    );
    act(() => screen.getByRole('button', { name: 'avisar' }).click());
    expect(screen.getByText('Personagem criado.')).toBeInTheDocument();
    act(() => vi.advanceTimersByTime(4000));
    expect(screen.queryByText('Personagem criado.')).not.toBeInTheDocument();
  });

  it('Fechar dispensa o aviso na hora', () => {
    render(
      <AvisosProvedor>
        <ListaAvisos />
        <BotaoQueAvisa />
      </AvisosProvedor>
    );
    act(() => screen.getByRole('button', { name: 'avisar' }).click());
    act(() => screen.getByRole('button', { name: 'Fechar aviso' }).click());
    expect(screen.queryByText('Personagem criado.')).not.toBeInTheDocument();
  });
});