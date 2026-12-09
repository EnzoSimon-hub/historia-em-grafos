/* Personagens e eventos usados nos testes (mesmos nomes do acervo de exemplo). */

export const HENRIQUE = {
  id: 'PER-0001', nome: 'Henrique VII', dinastia: 'Casa Tudor', nascimento: 1457, morte: 1509, regiao: 'Inglaterra'
};
export const ELIZABETH = {
  id: 'PER-0002', nome: 'Elizabeth I', dinastia: 'Casa Tudor', nascimento: 1533, morte: 1603, regiao: null
};
export const RICARDO = {
  id: 'PER-0003', nome: 'Ricardo III', dinastia: 'Casa York', nascimento: 1452, morte: 1485, regiao: 'Inglaterra'
};

export const BOSWORTH = {
  id: 'EVE-0001', nome: 'Batalha de Bosworth', data: '22 de agosto de 1485',
  descricao: 'Encerrou a Guerra das Rosas.'
};
export const ARMADA = {
  id: 'EVE-0002', nome: 'Derrota da Armada Espanhola', data: '1588', descricao: null
};

export const INGLATERRA = { id: 'LOC-0001', nome: 'Inglaterra', tipo: 'Reino', descricao: null };
export const YORK = { id: 'LOC-0002', nome: 'York', tipo: 'Cidade', descricao: null };

/* Sessão de curador gravada no localStorage pelos testes que precisam escrever. */
export const SESSAO_DE_TESTE = {
  usuario: 'curador', nome: 'Curador', papel: 'CURADOR', token: 'token-de-teste', expiraEm: '2999-01-01T00:00:00Z'
};
/* Mesma sessão com outro papel (novato ou confiável), para as telas de contribuição. */
export const sessaoCom = (papel, usuario = 'ana', nome = 'Ana Lima') => ({ ...SESSAO_DE_TESTE, usuario, nome, papel });

/* Catálogo de relações como a API devolve em /api/relacoes/tipos (proposta 6.4). */
const regra = (tipo, origem, destino) => ({ tipo, origem, destino });
export const TIPOS_DO_CATALOGO = [
  regra('PAI_DE', 'Personagem', 'Personagem'), regra('LUTOU_CONTRA', 'Personagem', 'Personagem'),
  regra('ALIOU_SE_COM', 'Personagem', 'Personagem'), regra('GOVERNOU', 'Personagem', 'Personagem'),
  regra('CAUSOU', 'Evento', 'Evento'), regra('PRECEDEU', 'Evento', 'Evento'),
  regra('INSPIROU', 'Evento', 'Evento'), regra('REVERTEU', 'Evento', 'Evento'),
  regra('NASCEU_EM', 'Personagem', 'Local'), regra('MORREU_EM', 'Personagem', 'Local'),
  regra('VIVEU_EM', 'Personagem', 'Local'), regra('GOVERNOU', 'Personagem', 'Local'),
  regra('PARTICIPOU_DA', 'Personagem', 'Evento'), regra('HOUVE_A', 'Local', 'Evento'), regra('CONTEM', 'Local', 'Local')
];

/* GET /api/grafo com o acervo dos testes: nós com os atributos de cada espécie. */
const no = (entidade, { id, nome, ...resto }) => ({ id, entidade, nome, atributos: resto });
const aresta = (origem, tipo, destino, descricao = null) => ({ origem, tipo, destino, descricao });
export const GRAFO_DE_TESTE = {
  nos: [
    no('Personagem', ELIZABETH), no('Personagem', HENRIQUE), no('Personagem', RICARDO),
    no('Evento', BOSWORTH), no('Evento', ARMADA),
    no('Local', INGLATERRA), no('Local', YORK)
  ],
  arestas: [
    aresta('PER-0001', 'LUTOU_CONTRA', 'PER-0003'),
    aresta('PER-0001', 'PARTICIPOU_DA', 'EVE-0001', 'Venceu e foi coroado.'),
    aresta('PER-0003', 'PARTICIPOU_DA', 'EVE-0001'),
    aresta('PER-0002', 'PARTICIPOU_DA', 'EVE-0002'),
    aresta('PER-0002', 'GOVERNOU', 'LOC-0001'),
    aresta('LOC-0001', 'CONTEM', 'LOC-0002'),
    aresta('LOC-0001', 'HOUVE_A', 'EVE-0001')
  ]
};
