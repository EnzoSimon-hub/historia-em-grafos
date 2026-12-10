import { requisitar } from './cliente';

/* Contas (POST /api/usuarios é público; o resto é do curador). */
export const cadastrar = ({ login, nome, senha }) =>
  requisitar('/usuarios', { metodo: 'POST', corpo: { login, nome, senha } });
export const listar = () => requisitar('/usuarios');
export const mudarPapel = (login, papel) =>
  requisitar(`/usuarios/${encodeURIComponent(login)}/papel`, { metodo: 'PUT', corpo: { papel } });
export const desfazer = (login) => requisitar(`/usuarios/${encodeURIComponent(login)}/desfazer`, { metodo: 'POST' });
