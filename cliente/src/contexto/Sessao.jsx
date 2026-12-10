import { createContext, useCallback, useContext, useEffect, useMemo, useReducer, useRef } from 'react';
import { ligarSessao } from '../api/cliente';
import { useAvisos } from './Avisos';

/*
 * Estado compartilhado da sessão: quem entrou (login, nome e papel), o token e
 * se a janela de login está aberta. Fica acima de todas as rotas, como os avisos.
 *
 * - Papel: NOVATO (propõe para revisão), CONFIAVEL (publica direto) ou
 *   CURADOR (publica, revisa a fila e decide em quem confiar).
 *
 * - A sessão é guardada no localStorage (proposta, seção 9) e relida ao abrir
 *   a página; sessão vencida ou com formato estranho é descartada.
 * - O token vai em toda requisição (api/cliente.js lê pelo ligarSessao).
 * - Se a API recusar a sessão (401), ou o prazo acabar com a página aberta,
 *   a sessão termina e o curador é avisado.
 */

export const CHAVE_DA_SESSAO = 'historia-em-grafos:sessao';
const SESSAO_EXPIRADA = 'Sua sessão expirou. Entre de novo.';
const MAIOR_ATRASO_MS = 2 ** 31 - 1;
const SessaoContexto = createContext(null);
export const PAPEIS = ['NOVATO', 'CONFIAVEL', 'CURADOR'];
/* Como o papel aparece no cabeçalho: "Ana Lima (novato)". */
export const ROTULO_DO_PAPEL = { NOVATO: 'novato', CONFIAVEL: 'confiável', CURADOR: 'curador' };

/*
 * O navegador pode bloquear o armazenamento (dados do site desligados): aí
 * localStorage lança SecurityError. A sessão continua funcionando só na
 * memória, e a página nunca fica em branco por causa disso.
 */
const armazenamento = {
  ler: () => { try { return localStorage.getItem(CHAVE_DA_SESSAO); } catch { return null; } },
  gravar: (valor) => { try { localStorage.setItem(CHAVE_DA_SESSAO, valor); } catch { /* só na memória */ } },
  apagar: () => { try { localStorage.removeItem(CHAVE_DA_SESSAO); } catch { /* nada guardado */ } }
};

/** Sessão guardada no navegador, ou null se não houver uma válida (a inválida é apagada). */
export function lerSessaoGuardada(agora = Date.now()) {
  const texto = armazenamento.ler();
  if (texto === null) return null;
  try {
    const { usuario, nome, papel, token, expiraEm } = JSON.parse(texto) ?? {};
    /* Sessão sem papel é da versão anterior (só curador): descarta e pede login de novo. */
    const valida = typeof usuario === 'string' && typeof token === 'string' && typeof expiraEm === 'string'
      && PAPEIS.includes(papel) && Date.parse(expiraEm) > agora;
    if (valida) return { usuario, nome: typeof nome === 'string' ? nome : usuario, papel, token, expiraEm };
  } catch {
    /* JSON quebrado: cai no descarte abaixo. */
  }
  armazenamento.apagar();
  return null;
}

const JANELA_FECHADA = { aberta: false, motivo: null };

export function sessaoReducer(estado, acao) {
  switch (acao.tipo) {
    case 'entrar':
      return { sessao: acao.sessao, janela: JANELA_FECHADA };
    case 'sair':
      return { ...estado, sessao: null };
    case 'abrirJanela':
      return { ...estado, janela: { aberta: true, motivo: acao.motivo ?? null } };
    case 'fecharJanela':
      return { ...estado, janela: JANELA_FECHADA };
    default:
      return estado;
  }
}

export function SessaoProvedor({ children }) {
  const { avisar } = useAvisos();
  const [estado, despachar] = useReducer(sessaoReducer, null, () => ({
    sessao: lerSessaoGuardada(), janela: JANELA_FECHADA
  }));
  const { sessao } = estado;

  /* api/cliente.js lê o token pela referência: sempre o atual, sem religar a cada mudança. */
  const tokenAtual = useRef(sessao?.token ?? null);
  tokenAtual.current = sessao?.token ?? null;

  useEffect(() => {
    if (sessao) armazenamento.gravar(JSON.stringify(sessao));
    else armazenamento.apagar();
  }, [sessao]);

  /* O que fazer quando a API recusar a sessão: sempre a versão atual (avisar pode mudar). */
  const aoRecusarAtual = useRef(null);
  aoRecusarAtual.current = (mensagem) => {
    despachar({ tipo: 'sair' });
    despachar({ tipo: 'abrirJanela', motivo: mensagem });
    avisar(mensagem, 'erro');
  };
  const ligacao = useMemo(() => ({
    lerToken: () => tokenAtual.current,
    aoRecusar: (mensagem) => aoRecusarAtual.current(mensagem)
  }), []);

  /*
   * Liga a sessão já no primeiro render. Os efeitos dos filhos rodam antes
   * dos efeitos deste provedor: uma tela que consulta a API ao abrir (fila,
   * minhas contribuições) mandaria a primeira requisição sem token se a
   * ligação esperasse um useEffect — e um F5 derrubaria a sessão.
   */
  const ligadaNoRender = useRef(false);
  if (!ligadaNoRender.current) {
    ligarSessao(ligacao);
    ligadaNoRender.current = true;
  }
  /*
   * Sem desligar na limpeza: no StrictMode (modo dev) a limpeza roda e os
   * efeitos dos filhos rodam de novo ANTES deste religar — a consulta repetida
   * sairia sem token. O provedor fica na raiz da aplicação; quem montar outro
   * provedor (um teste novo) liga a sessão dele já no render.
   */
  useEffect(() => {
    ligarSessao(ligacao);
  }, [ligacao]);

  /* Prazo do token: quando acabar com a página aberta, encerra a sessão. */
  useEffect(() => {
    const restante = sessao ? Date.parse(sessao.expiraEm) - Date.now() : 0;
    /* setTimeout dispara na hora se o prazo passar de ~24 dias; o token real vale 2 h. */
    if (!sessao || restante > MAIOR_ATRASO_MS) return undefined;
    const temporizador = setTimeout(() => {
      despachar({ tipo: 'sair' });
      avisar(SESSAO_EXPIRADA, 'erro');
    }, restante);
    return () => clearTimeout(temporizador);
  }, [sessao, avisar]);

  const entrar = useCallback((nova) => despachar({ tipo: 'entrar', sessao: nova }), []);
  const sair = useCallback(() => despachar({ tipo: 'sair' }), []);
  const abrirJanela = useCallback((motivo) => despachar({ tipo: 'abrirJanela', motivo }), []);
  const fecharJanela = useCallback(() => despachar({ tipo: 'fecharJanela' }), []);

  const valor = useMemo(() => {
    const papel = sessao?.papel ?? null;
    const ehCurador = papel === 'CURADOR';
    return {
      usuario: sessao?.usuario ?? null,
      nome: sessao?.nome ?? sessao?.usuario ?? null,
      papel,
      ehCurador,
      /* Confiável e curador publicam direto; novato envia para revisão. */
      podePublicar: papel === 'CONFIAVEL' || ehCurador,
      curador: ehCurador ? sessao.usuario : null,
      sessao, janela: estado.janela, entrar, sair, abrirJanela, fecharJanela
    };
  }, [sessao, estado.janela, entrar, sair, abrirJanela, fecharJanela]);
  return <SessaoContexto.Provider value={valor}>{children}</SessaoContexto.Provider>;
}

export function useSessao() {
  const contexto = useContext(SessaoContexto);
  if (!contexto) throw new Error('useSessao precisa estar dentro de <SessaoProvedor>.');
  return contexto;
}
