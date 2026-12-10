/* Como as contribuições aparecem na tela (Minhas contribuições e fila do curador). */

export const ROTULO_DA_OPERACAO = {
  CRIAR_PERSONAGEM: 'Novo personagem',
  EDITAR_PERSONAGEM: 'Edição de personagem',
  CRIAR_EVENTO: 'Novo evento',
  EDITAR_EVENTO: 'Edição de evento',
  CRIAR_LOCAL: 'Novo local',
  EDITAR_LOCAL: 'Edição de local',
  VINCULAR_RELACAO: 'Nova relação'
};

export const ROTULO_DO_ESTADO = { PENDENTE: 'Esperando revisão', APROVADA: 'Aprovada', RECUSADA: 'Recusada' };

/* Parecer da IA: categoria + evidência, nunca nota (decisão de projeto). Sem parecer = ainda auditando. */
export const ROTULO_DO_VEREDITO = {
  CONFIRMADO: 'Confirmado',
  CONTRADITO: 'Contradito',
  SEM_DADOS: 'Sem dados',
  INDISPONIVEL: 'Indisponível'
};

export const rotuloDoVeredito = (parecer) => (parecer ? ROTULO_DO_VEREDITO[parecer.veredito] ?? parecer.veredito : 'auditando…');

/** Resumo do que foi proposto: o nome, ou "origem —TIPO→ destino" numa relação. */
export function resumoDaContribuicao({ operacao, dados }, nomes = {}) {
  if (operacao === 'VINCULAR_RELACAO') {
    const nome = (id) => nomes[id] ?? id;
    return `${nome(dados?.origem)} —${dados?.tipo}→ ${nome(dados?.destino)}`;
  }
  return dados?.nome ?? '—';
}
