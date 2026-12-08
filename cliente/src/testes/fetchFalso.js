import { vi } from 'vitest';

/*
 * Substitui o fetch global por uma API de mentira.
 *
 *   simularFetch({
 *     'GET /api/personagens': { status: 200, corpo: [...] },
 *     'POST /api/personagens': (requisicao) => ({ status: 201, corpo: {...} })
 *   })
 *
 * A chave é "MÉTODO caminho", sem a query string. A função recebe
 * { metodo, url, caminho, busca, corpo } (corpo já convertido de JSON).
 * Rota não cadastrada responde 404 em problem+json, como a API real.
 */
export function simularFetch(rotas = {}) {
  const falso = vi.fn(async (url, opcoes = {}) => {
    const endereco = new URL(url, 'http://localhost');
    const metodo = (opcoes.method ?? 'GET').toUpperCase();
    const requisicao = {
      metodo,
      url: endereco.pathname + endereco.search,
      caminho: endereco.pathname,
      busca: endereco.searchParams,
      corpo: opcoes.body ? JSON.parse(opcoes.body) : undefined,
      cabecalhos: opcoes.headers ?? {}
    };
    const rota = rotas[`${metodo} ${endereco.pathname}`];
    const resposta = typeof rota === 'function'
      ? await rota(requisicao)
      : rota ?? { status: 404, corpo: problema(404, 'Rota não encontrada', `Não existe a rota ${endereco.pathname}.`) };
    return montarResposta(resposta);
  });
  globalThis.fetch = falso;
  return falso;
}

/** Corpo application/problem+json igual ao que a API devolve. */
export function problema(status, title, detail, extras = {}) {
  return { type: 'about:blank', title, status, detail, ...extras };
}

function montarResposta({ status = 200, corpo, texto }) {
  if (status === 204 || (corpo === undefined && texto === undefined)) {
    return new Response(null, { status });
  }
  if (texto !== undefined) {
    return new Response(texto, { status, headers: { 'Content-Type': 'text/plain' } });
  }
  const tipo = status >= 400 ? 'application/problem+json' : 'application/json';
  return new Response(JSON.stringify(corpo), { status, headers: { 'Content-Type': tipo } });
}