import { useEffect } from 'react';
import * as contribuicoes from '../api/contribuicoes';
import * as grafo from '../api/grafo';
import { useRecurso } from '../hooks/useRecurso';
import { Carregando } from './Carregando';
import { MensagemErro } from './MensagemErro';
import { ListaVazia } from './ListaVazia';
import { ItemDaFila } from './ItemDaFila';

const INTERVALO_MS = 5000;

/*
 * Fila de revisão do curador: as contribuições pendentes, com o que precisa
 * de atenção primeiro (a API já ordena: contradito, confirmado, sem dados…).
 * Enquanto algum item ainda está sendo auditado, a fila se atualiza sozinha.
 */
export function FilaDeContribuicoes() {
  const fila = useRecurso(() => contribuicoes.listar('PENDENTE'), []);
  const acervo = useRecurso(() => grafo.buscar(), []);
  const nomes = Object.fromEntries((acervo.dados?.nos ?? []).map((no) => [no.id, no.nome]));
  const auditando = (fila.dados ?? []).some((c) => !c.parecer);
  const { recarregar } = fila;

  useEffect(() => {
    if (!auditando) return undefined;
    const temporizador = setInterval(recarregar, INTERVALO_MS);
    return () => clearInterval(temporizador);
  }, [auditando, recarregar]);

  return (
    <section aria-labelledby="titulo-fila">
      <div className="barra">
        <h2 id="titulo-fila">Fila de revisão</h2>
        <div className="acoes" style={{ marginTop: 0 }}>
          <button type="button" onClick={recarregar}>Atualizar</button>
        </div>
      </div>
      <p>
        O parecer da IA ajuda a priorizar, mas não decide: aprovar publica a mudança com o nome de quem
        enviou; recusar devolve com o motivo.
      </p>
      {fila.carregando && !fila.dados && <Carregando texto="Carregando a fila…" />}
      {fila.erro && <MensagemErro erro={fila.erro} aoTentarDeNovo={recarregar} />}
      {fila.dados?.length === 0 && <ListaVazia texto="Nada esperando revisão." />}
      {fila.dados?.map((c) => <ItemDaFila key={c.id} contribuicao={c} nomes={nomes} aoDecidir={recarregar} />)}
    </section>
  );
}
