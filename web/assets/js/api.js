/* ==========================================================================
   História em Grafos — api.js (Etapa 05)
   --------------------------------------------------------------------------
   Módulo de comunicação: é o ÚNICO arquivo que conversa com o servidor.

   O servidor simulado é o json-server, que transforma servidor/db.json numa
   API REST. Cada lista do acervo vira um endereço:

     GET    /personagens        consulta a lista
     POST   /personagens        inclui um item
     DELETE /personagens/:id    remove um item

   Toda falha vira um Error com uma mensagem pronta para mostrar ao usuário.
   Assim, as páginas só precisam de um try/catch em volta da chamada.
   ========================================================================== */

const TEMPO_LIMITE_MS = 8000;

/* Função base de todas as chamadas. fetch() só rejeita a Promise quando não
   há resposta nenhuma; um erro 404 ou 500 chega como resposta normal, e por
   isso precisa ser conferido em resposta.ok. */
async function requisitar(caminho, opcoes = {}) {
  /* fetch() não tem limite de tempo próprio: AbortController cancela a
     chamada se o servidor não responder dentro do prazo. */
  const controle = new AbortController();
  const temporizador = setTimeout(() => controle.abort(), TEMPO_LIMITE_MS);

  try {
    const resposta = await fetch(caminho, { ...opcoes, signal: controle.signal });
    if (!resposta.ok) {
      throw new Error(`O servidor recusou a operação (erro ${resposta.status}).`, { cause: 'http' });
    }
    return await resposta.json();
  } catch (erro) {
    if (erro.cause === 'http') throw erro;
    if (erro.name === 'AbortError') {
      throw new Error('O servidor demorou demais para responder. Tente novamente.');
    }
    if (erro instanceof SyntaxError) {
      throw new Error('O servidor enviou uma resposta em formato inesperado.');
    }
    throw new Error('Não foi possível falar com o servidor. Confira se ele está ligado (npm start).');
  } finally {
    clearTimeout(temporizador);
  }
}

/* ── Consulta ───────────────────────────────────────────────────────────── */

/* As quatro listas são pedidas ao mesmo tempo. Promise.all espera todas e
   falha se qualquer uma falhar: a página nunca desenha um acervo pela metade. */
export async function buscarAcervo() {
  const [personagens, eventos, locais, relacoes] = await Promise.all([
    requisitar('/personagens'),
    requisitar('/eventos'),
    requisitar('/locais'),
    requisitar('/relacoes')
  ]);
  return { personagens, eventos, locais, relacoes };
}

/* ── Operações submetidas ao servidor ───────────────────────────────────── */

export function criarPersonagem(personagem) {
  return requisitar('/personagens', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(personagem)
  });
}

/* Remoção em cascata: primeiro as relações, depois a entidade. Nessa ordem,
   uma falha no meio nunca deixa relação apontando para entidade inexistente. */
export async function removerEntidade(lista, id, relacoes) {
  await Promise.all(relacoes.map((relacao) => requisitar(`/relacoes/${relacao.id}`, { method: 'DELETE' })));
  await requisitar(`/${lista}/${id}`, { method: 'DELETE' });
}
