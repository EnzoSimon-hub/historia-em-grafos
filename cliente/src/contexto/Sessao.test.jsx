import { act, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AvisosProvedor, ListaAvisos } from './Avisos';
import { CHAVE_DA_SESSAO, SessaoProvedor, lerSessaoGuardada, sessaoReducer, useSessao } from './Sessao';

const AGORA = Date.parse('2026-12-08T12:00:00Z');
const VALIDA = { usuario: 'curador', nome: 'Curador', papel: 'CURADOR', token: 'abc', expiraEm: '2026-12-08T14:00:00Z' };
const guardar = (valor) => localStorage.setItem(CHAVE_DA_SESSAO, typeof valor === 'string' ? valor : JSON.stringify(valor));

afterEach(() => {
  vi.useRealTimers();
});

describe('lerSessaoGuardada', () => {
  it('devolve a sessão guardada que ainda vale', () => {
    guardar(VALIDA);
    expect(lerSessaoGuardada(AGORA)).toEqual(VALIDA);
  });

  it.each([
    ['JSON quebrado', '{"usuario":'],
    ['objeto sem token', { usuario: 'curador', expiraEm: VALIDA.expiraEm }],
    ['expiraEm no passado', { ...VALIDA, expiraEm: '2026-12-08T11:59:59Z' }],
    ['expiraEm que não é data', { ...VALIDA, expiraEm: 'ontem' }],
    ['formato antigo (texto solto)', '"token-antigo"'],
    ['papel desconhecido', { ...VALIDA, papel: 'REI' }]
  ])('%s → visitante, e a chave é apagada', (_, valor) => {
    guardar(valor);
    expect(lerSessaoGuardada(AGORA)).toBeNull();
    expect(localStorage.getItem(CHAVE_DA_SESSAO)).toBeNull();
  });

  it('sessão antiga sem papel é descartada', () => {
    guardar({ usuario: 'curador', token: 'abc', expiraEm: '2026-12-08T14:00:00Z' });
    expect(lerSessaoGuardada(AGORA)).toBeNull();
    expect(localStorage.getItem(CHAVE_DA_SESSAO)).toBeNull();
  });

  it('sem nada guardado → visitante', () => {
    expect(lerSessaoGuardada(AGORA)).toBeNull();
  });

  it('navegador que bloqueia o armazenamento → visitante, sem quebrar', () => {
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => { throw new DOMException('bloqueado', 'SecurityError'); });
    vi.spyOn(Storage.prototype, 'removeItem').mockImplementation(() => { throw new DOMException('bloqueado', 'SecurityError'); });
    try {
      expect(lerSessaoGuardada(AGORA)).toBeNull();
    } finally {
      vi.restoreAllMocks();
    }
  });
});

describe('sessaoReducer', () => {
  const inicial = { sessao: null, janela: { aberta: true, motivo: 'Entre.' } };

  it('entrar guarda a sessão e fecha a janela', () => {
    expect(sessaoReducer(inicial, { tipo: 'entrar', sessao: VALIDA }))
      .toEqual({ sessao: VALIDA, janela: { aberta: false, motivo: null } });
  });

  it('sair limpa a sessão', () => {
    expect(sessaoReducer({ ...inicial, sessao: VALIDA }, { tipo: 'sair' }).sessao).toBeNull();
  });

  it('abrir e fechar a janela', () => {
    const aberta = sessaoReducer({ sessao: null, janela: { aberta: false, motivo: null } }, { tipo: 'abrirJanela', motivo: 'x' });
    expect(aberta.janela).toEqual({ aberta: true, motivo: 'x' });
    expect(sessaoReducer(aberta, { tipo: 'fecharJanela' }).janela).toEqual({ aberta: false, motivo: null });
  });
});

function QuemEsta() {
  const { curador } = useSessao();
  return <p>{curador ? `Curador: ${curador}` : 'Visitante'}</p>;
}

describe('SessaoProvedor', () => {
  it('encerra a sessão quando ela vence com a página aberta', () => {
    vi.useFakeTimers();
    vi.setSystemTime(AGORA);
    guardar({ ...VALIDA, expiraEm: '2026-12-08T12:01:00Z' });
    render(
      <AvisosProvedor>
        <SessaoProvedor>
          <ListaAvisos />
          <QuemEsta />
        </SessaoProvedor>
      </AvisosProvedor>
    );
    expect(screen.getByText('Curador: curador')).toBeInTheDocument();
    act(() => vi.advanceTimersByTime(60_000));
    expect(screen.getByText('Visitante')).toBeInTheDocument();
    expect(screen.getByText('Sua sessão expirou. Entre de novo.')).toBeInTheDocument();
    expect(localStorage.getItem(CHAVE_DA_SESSAO)).toBeNull();
  });

  it('com o armazenamento bloqueado a página abre como visitante e o login funciona', () => {
    const bloqueado = () => { throw new DOMException('bloqueado', 'SecurityError'); };
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(bloqueado);
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(bloqueado);
    vi.spyOn(Storage.prototype, 'removeItem').mockImplementation(bloqueado);
    function Entrar() {
      const { entrar } = useSessao();
      return <button type="button" onClick={() => entrar(VALIDA)}>entrar</button>;
    }
    try {
      render(
        <AvisosProvedor>
          <SessaoProvedor>
            <QuemEsta />
            <Entrar />
          </SessaoProvedor>
        </AvisosProvedor>
      );
      expect(screen.getByText('Visitante')).toBeInTheDocument();
      act(() => screen.getByRole('button', { name: 'entrar' }).click());
      expect(screen.getByText('Curador: curador')).toBeInTheDocument();
    } finally {
      vi.restoreAllMocks();
    }
  });
});
