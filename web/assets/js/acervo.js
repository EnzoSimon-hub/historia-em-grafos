/* ==========================================================================
   História em Grafos — acervo.js (Etapa 05)
   --------------------------------------------------------------------------
   Módulo de regras sobre os dados: consultas e utilitários de texto.

   Só trabalha com o objeto que recebe. Não sabe de onde os dados vieram nem
   mexe na tela: buscar no servidor é papel de api.js, e avisar o usuário é
   papel de estados.js.
   ========================================================================== */

/* ── Consultas sobre o acervo ─────────────────────────────────────────── */

/* Junta os três arrays de entidades num só, marcando o tipo de cada uma. */
export function todasAsEntidades(acervo) {
  return [].concat(
    acervo.personagens.map(function (p) { return Object.assign({ tipo: 'Personagem' }, p); }),
    acervo.eventos.map(function (e) { return Object.assign({ tipo: 'Evento' }, e); }),
    acervo.locais.map(function (l) { return Object.assign({ tipoLocal: l.tipo }, l, { tipo: 'Local' }); })
  );
}

export function buscarEntidade(acervo, id) {
  return todasAsEntidades(acervo).find(function (entidade) { return entidade.id === id; });
}

/* Todas as relações que chegam ou saem de uma entidade. */
export function relacoesDe(acervo, id) {
  return acervo.relacoes.filter(function (r) { return r.origem === id || r.destino === id; });
}

/* Próximo identificador livre: PER-0006 → PER-0007. */
export function proximoId(lista, prefixo) {
  const maior = lista
    .map(function (item) { return parseInt(item.id.split('-')[1], 10); })
    .filter(function (numero) { return !Number.isNaN(numero); })
    .reduce(function (a, b) { return Math.max(a, b); }, 0);
  return prefixo + '-' + String(maior + 1).padStart(4, '0');
}

/* ── Utilitários de texto ─────────────────────────────────────────────── */

/* "Élisabeth " → "elisabeth": a busca e a checagem de nome duplicado
   ignoram maiúsculas, acentos e espaços nas pontas. */
export function normalizar(texto) {
  return String(texto)
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .toLowerCase()
    .trim();
}

/* "Casa Tudor" → "tudor". É o valor usado no filtro de dinastia e na URL,
   compatível com os valores que o formulário da Etapa 02 já enviava. */
export function slugDinastia(dinastia) {
  return normalizar(dinastia).replace(/^casa\s+/, '').replace(/\s+/g, '-');
}

export function formatarPeriodo(personagem) {
  const inicio = personagem.nascimento === null ? '?' : personagem.nascimento;
  const fim = personagem.morte === null ? '?' : personagem.morte;
  return inicio + ' – ' + fim;
}

export function plural(quantidade, singular, pluralTexto) {
  return quantidade + ' ' + (quantidade === 1 ? singular : pluralTexto);
}
