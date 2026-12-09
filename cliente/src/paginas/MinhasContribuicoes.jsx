import { Link } from 'react-router';
import * as contribuicoes from '../api/contribuicoes';
import { useRecurso } from '../hooks/useRecurso';
import { Carregando } from '../componentes/Carregando';
import { MensagemErro } from '../componentes/MensagemErro';
import { ListaVazia } from '../componentes/ListaVazia';
import { Trilha } from '../componentes/Trilha';
import {
  ROTULO_DA_OPERACAO, ROTULO_DO_ESTADO, resumoDaContribuicao, rotuloDoVeredito
} from '../dominio/contribuicoes';

/*
 * /minhas-contribuicoes — o que a pessoa enviou e o que aconteceu com cada
 * envio: esperando, aprovado ou recusado (com o motivo), e o parecer da IA.
 */
export function MinhasContribuicoes() {
  const { dados, carregando, erro, recarregar } = useRecurso(() => contribuicoes.listar(), []);

  return (
    <>
      <Trilha itens={[{ rotulo: 'Início', para: '/' }, { rotulo: 'Minhas contribuições' }]} />
      <div className="barra">
        <h2>Minhas contribuições</h2>
        <div className="acoes" style={{ marginTop: 0 }}>
          <button type="button" onClick={recarregar}>Atualizar</button>
        </div>
      </div>
      <p>
        Cada envio passa pela revisão do curador. A IA confere no Wikidata e dá um parecer, mas quem
        decide é sempre uma pessoa.
      </p>

      {carregando && !dados && <Carregando texto="Carregando contribuições…" />}
      {erro && <MensagemErro erro={erro} aoTentarDeNovo={recarregar} />}
      {dados?.length === 0 && (
        <ListaVazia texto="Você ainda não enviou nenhuma contribuição.">
          <Link className="botao" to="/personagens/novo">Propor um personagem</Link>
        </ListaVazia>
      )}

      {dados?.length > 0 && (
        <div className="rolagem">
          <table>
            <thead>
              <tr>
                <th scope="col">Enviada em</th>
                <th scope="col">O quê</th>
                <th scope="col">Proposta</th>
                <th scope="col">Situação</th>
                <th scope="col">Motivo</th>
                <th scope="col">Parecer da IA</th>
              </tr>
            </thead>
            <tbody>
              {dados.map((c) => (
                <tr key={c.id}>
                  <td><small>{c.criadaEm ? new Date(c.criadaEm).toLocaleString('pt-BR') : '—'}</small></td>
                  <td>{ROTULO_DA_OPERACAO[c.operacao] ?? c.operacao}</td>
                  <td>{resumoDaContribuicao(c)}</td>
                  <td><span className={`estado estado-${c.estado?.toLowerCase()}`}>{ROTULO_DO_ESTADO[c.estado] ?? c.estado}</span></td>
                  <td>{c.motivo ?? ''}</td>
                  <td>{rotuloDoVeredito(c.parecer)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
