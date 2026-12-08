import { requisitar } from './cliente';

/* Login do curador (POST /api/sessao): devolve { usuario, token, expiraEm }. */
export const entrar = (usuario, senha) => requisitar('/sessao', { metodo: 'POST', corpo: { usuario, senha } });
