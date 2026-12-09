import { requisitar } from './cliente';

/* Fila de contribuições (POST /api/contribuicoes e o que o curador faz com elas). */

export const propor = ({ operacao, alvo = null, dados }) =>
  requisitar('/contribuicoes', { metodo: 'POST', corpo: { operacao, alvo, dados } });
export const listar = (estado) => requisitar(estado ? `/contribuicoes?estado=${encodeURIComponent(estado)}` : '/contribuicoes');
export const aprovar = (id) => requisitar(`/contribuicoes/${encodeURIComponent(id)}/aprovar`, { metodo: 'POST' });
export const recusar = (id, motivo) =>
  requisitar(`/contribuicoes/${encodeURIComponent(id)}/recusar`, { metodo: 'POST', corpo: { motivo } });
export const auditar = (id) => requisitar(`/contribuicoes/${encodeURIComponent(id)}/auditar`, { metodo: 'POST' });
