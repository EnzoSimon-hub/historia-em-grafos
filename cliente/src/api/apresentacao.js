import { requisitar } from './cliente';

export const reiniciar = () => requisitar('/apresentacao/reiniciar', { metodo: 'POST' });
