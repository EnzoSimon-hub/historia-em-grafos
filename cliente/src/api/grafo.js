import { requisitar } from './cliente';

/* O acervo inteiro de uma vez: { nos: [...], arestas: [...] } (Etapa 08). */
export const buscar = () => requisitar('/grafo');
