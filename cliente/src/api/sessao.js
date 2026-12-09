import { requisitar } from './cliente';

/* Login (POST /api/sessao): devolve { usuario, nome, papel, token, expiraEm }. */
export const entrar = (usuario, senha) => requisitar('/sessao', { metodo: 'POST', corpo: { usuario, senha } });
