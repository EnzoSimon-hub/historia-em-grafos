import { comBusca, requisitar } from './cliente';

/* Rotas /api/eventos (Etapa 07). */

export const listar = (nome) => requisitar(comBusca('/eventos', nome));
export const buscar = (id) => requisitar(`/eventos/${encodeURIComponent(id)}`);
export const criar = (entrada) => requisitar('/eventos', { metodo: 'POST', corpo: entrada });
export const atualizar = (id, entrada) =>
  requisitar(`/eventos/${encodeURIComponent(id)}`, { metodo: 'PUT', corpo: entrada });
export const remover = (id) => requisitar(`/eventos/${encodeURIComponent(id)}`, { metodo: 'DELETE' });