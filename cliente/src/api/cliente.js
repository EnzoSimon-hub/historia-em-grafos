/*
 * Camada de comunicação com a API Spring Boot (Etapas 06 a 08).
 * É o ÚNICO lugar do cliente que chama fetch(). Toda falha vira um ErroDaApi
 * com uma mensagem pronta para mostrar na tela; as páginas não precisam
 * conhecer códigos HTTP nem o formato problem+json (RFC 9457) da API.
 */

const BASE = '/api';
const TEMPO_LIMITE_MS = 8000;

export const MENSAGEM_API_INACESSIVEL =
  'Não foi possível falar com a API. Confira se ela está ligada (porta 8080).';
const MENSAGEM_DEMORA = 'A API demorou demais para responder. Tente novamente.';

export class ErroDaApi extends Error {
  /**
   * @param {string} mensagem texto para o usuário
   * @param {number|null} status código HTTP; null quando não houve resposta
   * @param {Record<string,string>} campos erros de validação por campo (400)
   */
  constructor(mensagem, status = null, campos = {}) {
    super(mensagem);
    this.name = 'ErroDaApi';
    this.mensagem = mensagem;
    this.status = status;
    this.campos = campos;
  }
}

/*
 * Ligação com a sessão do curador (contexto/Sessao.jsx). Este arquivo não
 * conhece React: o provedor da sessão diz como ler o token atual e o que fazer
 * quando a API recusar a sessão (401).
 */
const SEM_SESSAO = { lerToken: () => null, aoRecusar: () => {} };
let sessao = SEM_SESSAO;

/** Liga a sessão; devolve a função que desliga (usada na limpeza do useEffect). */
export function ligarSessao({ lerToken, aoRecusar }) {
  const ligada = { lerToken, aoRecusar };
  sessao = ligada;
  return () => {
    if (sessao === ligada) sessao = SEM_SESSAO;
  };
}

function cabecalhos(corpo) {
  const lista = {};
  if (corpo !== undefined) lista['Content-Type'] = 'application/json';
  const token = sessao.lerToken();
  if (token) lista.Authorization = `Bearer ${token}`;
  return lista;
}

export async function requisitar(caminho, { metodo = 'GET', corpo } = {}) {
  /* fetch() não tem limite de tempo próprio: o AbortController cancela a
     chamada se a API não responder dentro do prazo. */
  const controle = new AbortController();
  const temporizador = setTimeout(() => controle.abort(), TEMPO_LIMITE_MS);

  let resposta;
  try {
    resposta = await fetch(BASE + caminho, {
      method: metodo,
      headers: cabecalhos(corpo),
      body: corpo === undefined ? undefined : JSON.stringify(corpo),
      signal: controle.signal
    });
  } catch (erro) {
    if (erro?.name === 'AbortError') throw new ErroDaApi(MENSAGEM_DEMORA);
    throw new ErroDaApi(MENSAGEM_API_INACESSIVEL);
  } finally {
    clearTimeout(temporizador);
  }

  const dados = lerJson(await resposta.text());
  if (resposta.ok) {
    return resposta.status === 204 ? null : dados;
  }
  const erro = erroDaResposta(resposta.status, dados);
  /* 401 fora do login = token vencido ou inválido: a sessão acaba e o curador
     é convidado a entrar de novo. No login, 401 é só senha errada. */
  if (resposta.status === 401 && caminho !== '/sessao') sessao.aoRecusar(erro.mensagem);
  throw erro;
}

function lerJson(texto) {
  if (!texto) return null;
  try {
    return JSON.parse(texto);
  } catch {
    return null;
  }
}

/* fetch() não rejeita em 404 ou 500: a resposta chega normalmente e o erro
   precisa ser montado a partir do status e do corpo problem+json. */
function erroDaResposta(status, dados) {
  const detalhe = typeof dados?.detail === 'string' ? dados.detail : null;
  if (!detalhe) {
    /* Com a API desligada, o proxy do Vite responde 5xx sem corpo JSON. */
    const mensagem = status >= 500 ? MENSAGEM_API_INACESSIVEL : `A API respondeu com erro ${status}.`;
    return new ErroDaApi(mensagem, status);
  }
  const campos = {};
  for (const { campo, mensagem } of Array.isArray(dados.erros) ? dados.erros : []) {
    campos[campo] = mensagem;
  }
  return new ErroDaApi(detalhe, status, campos);
}

/** Monta "?nome=..." só quando há texto de busca. */
export function comBusca(caminho, nome) {
  const texto = nome?.trim();
  return texto ? `${caminho}?nome=${encodeURIComponent(texto)}` : caminho;
}