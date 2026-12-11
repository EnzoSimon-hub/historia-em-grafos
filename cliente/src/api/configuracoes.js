import { requisitar } from './cliente';

/* Aba Configurações do painel (só o curador): ajustes da IA auditora. */

export const ler = () => requisitar('/configuracoes');
export const salvar = ({ auditoriaAutomatica, modelo, limiteDiario }) =>
  requisitar('/configuracoes', { metodo: 'PUT', corpo: { auditoriaAutomatica, modelo, limiteDiario } });
export const testarCredencial = () => requisitar('/configuracoes/credencial/teste', { metodo: 'POST' });
