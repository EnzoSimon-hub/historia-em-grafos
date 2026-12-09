import { useState } from 'react';
import * as contribuicoes from '../api/contribuicoes';
import { useEnvio } from '../hooks/useEnvio';
import { useAvisos } from '../contexto/Avisos';
import { ROTULO_DA_OPERACAO, resumoDaContribuicao } from '../dominio/contribuicoes';
import { Campo } from './Campo';
import { MensagemErro } from './MensagemErro';
import { ParecerDaIa } from './ParecerDaIa';

const ROTULO_DO_CAMPO = {
  nome: 'Nome', dinastia: 'Dinastia', regiao: 'Região', nascimento: 'Nascimento', morte: 'Morte',
  data: 'Data', descricao: 'Descrição', tipo: 'Tipo'
};
const vazio = (valor) => (valor === null || valor === undefined || valor === '' ? '—' : String(valor));
const plural = (n, um, varios) => `${n} ${n === 1 ? um : varios}`;

/** Campos que a edição muda: "Dinastia: Tudor → Casa de Tudor". */
export function diferencas(atual, dados) {
  if (!atual || !dados) return [];
  return Object.keys(ROTULO_DO_CAMPO)
    .filter((campo) => campo in dados && vazio(atual[campo]) !== vazio(dados[campo]))
    .map((campo) => `${ROTULO_DO_CAMPO[campo]}: ${vazio(atual[campo])} → ${vazio(dados[campo])}`);
}

/*
 * Uma contribuição na fila do curador: o que se propõe, quem mandou (e o
 * histórico dessa pessoa), a fonte, o parecer da IA e as decisões.
 */
export function ItemDaFila({ contribuicao: c, nomes, aoDecidir }) {
  const { avisar } = useAvisos();
  const [recusando, setRecusando] = useState(false);
  const [motivo, setMotivo] = useState('');
  const [erroMotivo, setErroMotivo] = useState(null);
  const decisao = useEnvio(async (acao) => acao());

  async function aprovar() {
    if (await decisao.enviar(() => contribuicoes.aprovar(c.id))) {
      avisar('Contribuição aprovada e publicada.');
      aoDecidir();
    }
  }

  async function recusar() {
    if (!motivo.trim()) {
      setErroMotivo('é obrigatório');
      return;
    }
    setErroMotivo(null);
    if (await decisao.enviar(() => contribuicoes.recusar(c.id, motivo.trim()))) {
      avisar('Contribuição recusada.');
      aoDecidir();
    }
  }

  async function auditar() {
    if (await decisao.enviar(() => contribuicoes.auditar(c.id))) aoDecidir();
  }

  const mudancas = diferencas(c.atual, c.dados);
  return (
    <article className="item-fila">
      <header>
        <h3>{ROTULO_DA_OPERACAO[c.operacao] ?? c.operacao}: {resumoDaContribuicao(c, nomes)}</h3>
        <small>
          Enviada por <strong>{`${c.enviadaPor} (${plural(c.aprovadasDoAutor, 'aprovada', 'aprovadas')}, ${plural(c.recusadasDoAutor, 'recusada', 'recusadas')})`}</strong>
          {c.criadaEm && <> em {new Date(c.criadaEm).toLocaleString('pt-BR')}</>}
        </small>
      </header>

      {mudancas.length > 0 && (
        <ul className="mudancas" aria-label="O que muda">
          {mudancas.map((m) => <li key={m}>{m}</li>)}
        </ul>
      )}
      {c.dados?.descricao && c.operacao === 'VINCULAR_RELACAO' && <p><small>Descrição: {c.dados.descricao}</small></p>}
      <p className="fonte-proposta">Fonte: <cite>{c.fonte}</cite></p>

      <ParecerDaIa parecer={c.parecer} />

      {decisao.erro && <MensagemErro erro={decisao.erro} />}

      {recusando && (
        <div className="recusa">
          <Campo id={`motivo-${c.id}`} rotulo="Motivo da recusa" obrigatorio erro={erroMotivo}
                 ajuda="A pessoa vê esse motivo em Minhas contribuições.">
            <textarea rows={2} maxLength={300} value={motivo} onChange={(e) => setMotivo(e.target.value)} />
          </Campo>
        </div>
      )}

      <div className="acoes">
        {!recusando && (
          <>
            <button type="button" className="botao-principal" onClick={aprovar} disabled={decisao.enviando}>Aprovar</button>
            <button type="button" className="botao-perigo" onClick={() => setRecusando(true)} disabled={decisao.enviando}>Recusar</button>
            <button type="button" onClick={auditar} disabled={decisao.enviando}>Auditar de novo</button>
          </>
        )}
        {recusando && (
          <>
            <button type="button" className="botao-perigo" onClick={recusar} disabled={decisao.enviando}>Confirmar recusa</button>
            <button type="button" onClick={() => { setRecusando(false); setErroMotivo(null); }} disabled={decisao.enviando}>Cancelar</button>
          </>
        )}
      </div>
    </article>
  );
}
