import { Link } from 'react-router';
import * as relacoes from '../api/relacoes';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { useAvisos } from '../contexto/Avisos';
import { useSessao } from '../contexto/Sessao';
import { agruparConexoes, textoDaFonte } from '../dominio/conexoes';
import { rotaDa } from '../dominio/entidades';
import { Carregando } from './Carregando';
import { MensagemErro } from './MensagemErro';

/*
 * Seção "Conexões" das fichas (personagem, evento e local): todas as relações
 * da entidade, agrupadas por tipo, com cada vizinho clicável. Tem consulta
 * própria: remover uma relação recarrega só esta seção, e se ela falhar os
 * atributos da ficha continuam na tela.
 */
export function Conexoes({ entidadeId }) {
  const { usuario, podePublicar } = useSessao();
  const { avisar } = useAvisos();
  const { dados, carregando, erro, recarregar } = useRecurso(() => relacoes.daEntidade(entidadeId), [entidadeId]);
  const remocao = useEnvio(async (relacao) => {
    await relacoes.desvincular(relacao);
    return true;
  });

  async function remover(relacao) {
    if (await remocao.enviar(relacao)) {
      avisar('Relação removida.');
      recarregar();
    }
  }

  const grupos = dados ? agruparConexoes(entidadeId, dados) : [];

  return (
    <section aria-labelledby="titulo-conexoes">
      <div className="barra">
        <h3 id="titulo-conexoes">Conexões</h3>
        {usuario && (
          <Link className="botao" to={`/relacoes/nova?origem=${encodeURIComponent(entidadeId)}`}>Criar relação</Link>
        )}
      </div>

      {carregando && !dados && <Carregando texto="Carregando conexões…" />}
      {erro && <MensagemErro erro={erro} aoTentarDeNovo={recarregar} />}
      {remocao.erro && <MensagemErro erro={remocao.erro} />}
      {dados?.length === 0 && <p><small>Nenhuma conexão registrada.</small></p>}

      {grupos.map((grupo) => (
        <ul key={grupo.chave} className="conexoes">
          {grupo.itens.map(({ vizinho, descricao, fonte, autor, relacao }) => (
            <li key={vizinho.id}>
              <span className="tipo-relacao">{grupo.rotulo}</span>
              <Link to={rotaDa(vizinho)}>{vizinho.nome}</Link>
              {descricao && <small>{descricao}</small>}
              <small className="fonte-conexao">{textoDaFonte({ fonte, autor })}</small>
              {podePublicar && (
                <button
                  type="button"
                  className="botao-perigo"
                  aria-label={`Remover ${grupo.rotulo} ${vizinho.nome}`}
                  onClick={() => remover(relacao)}
                  disabled={remocao.enviando}
                >
                  Remover
                </button>
              )}
            </li>
          ))}
        </ul>
      ))}
    </section>
  );
}
