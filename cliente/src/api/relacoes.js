import { requisitar } from './cliente';

/*
 * Relações tipadas entre entidades (Etapa 08). Uma relação é identificada por
 * origem, tipo e destino; o catálogo (/relacoes/tipos) diz quais pares valem.
 */

export const tipos = () => requisitar('/relacoes/tipos');
export const daEntidade = (id) => requisitar(`/relacoes?entidade=${encodeURIComponent(id)}`);
export const vincular = (entrada) => requisitar('/relacoes', { metodo: 'PUT', corpo: entrada });
export const desvincular = ({ origem, tipo, destino }) =>
  requisitar(`/relacoes?${new URLSearchParams({ origem, tipo, destino })}`, { metodo: 'DELETE' });
