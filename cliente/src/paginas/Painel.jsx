import { useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import * as grafo from '../api/grafo';
import * as personagens from '../api/personagens';
import * as eventos from '../api/eventos';
import * as locais from '../api/locais';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { useAvisos } from '../contexto/Avisos';
import { useSessao } from '../contexto/Sessao';
import { ESPECIES, rotaDa } from '../dominio/entidades';
import { NumerosDoAcervo } from '../componentes/NumerosDoAcervo';
import { BuscaPorNome } from '../componentes/BuscaPorNome';
import { Carregando } from '../componentes/Carregando';
import { MensagemErro } from '../componentes/MensagemErro';
import { ListaVazia } from '../componentes/ListaVazia';
import { ConfirmarExclusao } from '../componentes/ConfirmarExclusao';
import { FilaDeContribuicoes } from '../componentes/FilaDeContribuicoes';
import { Pessoas } from '../componentes/Pessoas';
import { Configuracoes } from '../componentes/Configuracoes';

const PLURAL = { Personagem: 'Personagens', Evento: 'Eventos', Local: 'Locais' };
const REMOVER = { Personagem: personagens.remover, Evento: eventos.remover, Local: locais.remover };

/** Frase da confirmação: num acervo em rede, excluir um nó apaga as arestas dele. */
function textoDaCascata(quantas) {
  if (quantas === 0) return 'Nenhuma relação está ligada a esta entidade.';
  if (quantas === 1) return '1 relação ligada a esta entidade também será apagada.';
  return `${quantas} relações ligadas a esta entidade também serão apagadas.`;
}

/*
 * /painel (proposta 7.2): números e tabela de todas as entidades, lidos do
 * grafo. Leitura para todos; criar e editar para quem tem conta (novato envia para revisão); excluir para confiável e curador.
 * Busca e filtro ficam na URL e filtram no navegador (os dados já vieram).
 * Depois de excluir, o grafo é consultado de novo: números e tabela mudam juntos.
 */
export function Painel() {
  const { ehCurador } = useSessao();
  const [parametros, setParametros] = useSearchParams();
  const pedida = parametros.get('aba');
  /* Fila, Pessoas e Configurações são só do curador; qualquer outro valor cai no Acervo. */
  const aba = ehCurador && ABAS.some(({ chave }) => chave === pedida) ? pedida : 'acervo';
  const trocarAba = (chave) => setParametros(chave === 'acervo' ? {} : { aba: chave });

  return (
    <>
      {ehCurador && (
        <div className="abas" role="tablist" aria-label="Seções do painel">
          {[{ chave: 'acervo', rotulo: 'Acervo' }, ...ABAS].map(({ chave, rotulo }) => (
            <button key={chave} type="button" role="tab" aria-selected={aba === chave}
                    className={aba === chave ? 'aba aba-ativa' : 'aba'} onClick={() => trocarAba(chave)}>
              {rotulo}
            </button>
          ))}
        </div>
      )}
      {aba === 'acervo' && <AbaAcervo />}
      {aba === 'fila' && <FilaDeContribuicoes />}
      {aba === 'pessoas' && <Pessoas />}
      {aba === 'configuracoes' && <Configuracoes />}
    </>
  );
}

const ABAS = [
  { chave: 'fila', rotulo: 'Fila de revisão' },
  { chave: 'pessoas', rotulo: 'Pessoas' },
  { chave: 'configuracoes', rotulo: 'Configurações' }
];

/* A aba de sempre: números, busca e tabela das entidades. */
function AbaAcervo() {
  const { usuario, podePublicar } = useSessao();
  const { avisar } = useAvisos();
  const [parametros, setParametros] = useSearchParams();
  const { dados, carregando, erro, recarregar } = useRecurso(() => grafo.buscar(), []);
  const [excluindo, setExcluindo] = useState(null);
  const exclusao = useEnvio(async (entidade) => {
    await REMOVER[entidade.entidade](entidade.id);
    return true;
  });

  const nome = parametros.get('nome') ?? '';
  const especie = ESPECIES.includes(parametros.get('entidade')) ? parametros.get('entidade') : '';
  const mudarFiltro = (chave, valor) => {
    const novos = new URLSearchParams(parametros);
    if (valor) novos.set(chave, valor);
    else novos.delete(chave);
    setParametros(novos);
  };

  const relacoesDe = (id) => (dados?.arestas ?? []).filter((a) => a.origem === id || a.destino === id).length;
  const linhas = (dados?.nos ?? []).filter((no) => (!especie || no.entidade === especie)
    && no.nome.toLowerCase().includes(nome.toLowerCase()));

  async function excluir() {
    if (await exclusao.enviar(excluindo)) {
      avisar(`${excluindo.nome} excluído do acervo.`);
      setExcluindo(null);
      recarregar();
    }
  }

  return (
    <>
      <div className="barra">
        <h2>Painel do Curador</h2>
        {usuario && (
          <div className="acoes" style={{ marginTop: 0 }}>
            <Link className="botao" to="/personagens/novo">+ Novo personagem</Link>
            <Link className="botao" to="/eventos/novo">+ Novo evento</Link>
            <Link className="botao" to="/locais/novo">+ Novo local</Link>
            <Link className="botao botao-principal" to="/relacoes/nova">+ Nova relação</Link>
          </div>
        )}
      </div>

      {carregando && !dados && <Carregando texto="Carregando acervo…" />}
      {erro && <MensagemErro erro={erro} aoTentarDeNovo={recarregar} />}

      {dados && (
        <>
          <section aria-labelledby="titulo-numeros">
            <h3 id="titulo-numeros">Acervo em números</h3>
            <NumerosDoAcervo grafo={dados} />
          </section>

          <section aria-labelledby="titulo-entidades">
            <h3 id="titulo-entidades">Entidades cadastradas</h3>
            <div className="filtros-painel">
              <BuscaPorNome valorInicial={nome} aoBuscar={(texto) => mudarFiltro('nome', texto)} exemplo="Ex.: Henrique" />
              <div className="campo">
                <label htmlFor="painel-entidade">Tipo de entidade</label>
                <select id="painel-entidade" value={especie} onChange={(evento) => mudarFiltro('entidade', evento.target.value)}>
                  <option value="">Todos os tipos</option>
                  {ESPECIES.map((e) => <option key={e} value={e}>{PLURAL[e]}</option>)}
                </select>
              </div>
            </div>

            {linhas.length === 0
              ? <ListaVazia texto="Nenhuma entidade encontrada." />
              : (
                <div className="rolagem">
                  <table aria-labelledby="titulo-tabela">
                    <caption id="titulo-tabela">Entidades do acervo</caption>
                    <thead>
                      <tr>
                        <th scope="col">Identificador</th>
                        <th scope="col">Tipo</th>
                        <th scope="col">Nome</th>
                        <th scope="col">Relações</th>
                        {usuario && <th scope="col">Ações</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {linhas.map((no) => (
                        <tr key={no.id}>
                          <td><small>{no.id}</small></td>
                          <td>{no.entidade}</td>
                          <td><Link to={rotaDa(no)}>{no.nome}</Link></td>
                          <td>{relacoesDe(no.id)}</td>
                          {usuario && (
                            <td>
                              <Link className="botao" to={`${rotaDa(no)}/editar`}>Editar</Link>
                              {podePublicar && (
                                <button type="button" className="botao-perigo" onClick={() => { exclusao.limpar(); setExcluindo(no); }}>Excluir</button>
                              )}
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
          </section>
        </>
      )}

      <ConfirmarExclusao
        aberto={excluindo !== null}
        titulo={`Excluir ${excluindo?.nome}?`}
        texto={excluindo ? textoDaCascata(relacoesDe(excluindo.id)) : ''}
        aoConfirmar={excluir}
        aoCancelar={() => setExcluindo(null)}
        enviando={exclusao.enviando}
        erro={exclusao.erro}
      />
    </>
  );
}
