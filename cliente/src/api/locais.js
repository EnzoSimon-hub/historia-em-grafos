import { comBusca, requisitar } from './cliente';

/* Rotas /api/locais (Etapa 08). */

export const listar = (nome) => requisitar(comBusca('/locais', nome));
export const buscar = (id) => requisitar(`/locais/${encodeURIComponent(id)}`);
export const criar = (entrada) => requisitar('/locais', { metodo: 'POST', corpo: entrada });
export const atualizar = (id, entrada) =>
  requisitar(`/locais/${encodeURIComponent(id)}`, { metodo: 'PUT', corpo: entrada });
export const remover = (id) => requisitar(`/locais/${encodeURIComponent(id)}`, { metodo: 'DELETE' });