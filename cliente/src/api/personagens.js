import { comBusca, requisitar } from './cliente';

/* Rotas /api/personagens (Etapa 06). */

export const listar = (nome) => requisitar(comBusca('/personagens', nome));
export const buscar = (id) => requisitar(`/personagens/${encodeURIComponent(id)}`);
export const criar = (entrada) => requisitar('/personagens', { metodo: 'POST', corpo: entrada });
export const atualizar = (id, entrada) =>
  requisitar(`/personagens/${encodeURIComponent(id)}`, { metodo: 'PUT', corpo: entrada });
export const remover = (id) => requisitar(`/personagens/${encodeURIComponent(id)}`, { metodo: 'DELETE' });