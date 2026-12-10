import * as personagens from './personagens';
import * as eventos from './eventos';
import * as locais from './locais';
import * as relacoes from './relacoes';
import * as contribuicoes from './contribuicoes';

/*
 * Um só caminho para gravar, qualquer que seja o papel:
 * - NOVATO: a mudança vira contribuição e espera o curador (nada muda no acervo);
 * - CONFIAVEL e CURADOR: vai direto para a rota de escrita de sempre.
 * As telas não precisam saber a diferença, só olham `enviadaParaRevisao`.
 */
const DIRETAS = {
  CRIAR_PERSONAGEM: ({ dados }) => personagens.criar(dados),
  EDITAR_PERSONAGEM: ({ alvo, dados }) => personagens.atualizar(alvo, dados),
  CRIAR_EVENTO: ({ dados }) => eventos.criar(dados),
  EDITAR_EVENTO: ({ alvo, dados }) => eventos.atualizar(alvo, dados),
  CRIAR_LOCAL: ({ dados }) => locais.criar(dados),
  EDITAR_LOCAL: ({ alvo, dados }) => locais.atualizar(alvo, dados),
  VINCULAR_RELACAO: ({ dados }) => relacoes.vincular(dados)
};

export const ENVIADO_PARA_REVISAO = 'Enviado para revisão. Aparece no acervo depois de aprovado.';

export async function gravar(papel, operacao, { alvo = null, dados }) {
  if (papel === 'NOVATO') {
    return { enviadaParaRevisao: true, contribuicao: await contribuicoes.propor({ operacao, alvo, dados }) };
  }
  return { enviadaParaRevisao: false, resposta: await DIRETAS[operacao]({ alvo, dados }) };
}
