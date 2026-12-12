import { useState } from 'react';
import { reiniciar } from '../api/apresentacao';
import { useEnvio } from '../hooks/useEnvio';
import { MensagemErro } from './MensagemErro';

/*
 * Botão dos ensaios: só aparece em /painel?aba=configuracoes&ensaio. Esconder é só para
 * não poluir a tela; quem protege é a API, que aceita apenas o curador.
 */
export function ReiniciarApresentacao({ aoReiniciar }) {
  const [confirmando, setConfirmando] = useState(false);
  const [resultado, setResultado] = useState(null);
  const envio = useEnvio(reiniciar);

  async function confirmar() {
    const resposta = await envio.enviar();
    setConfirmando(false);
    if (resposta) {
      setResultado(resposta);
      aoReiniciar();
    }
  }

  const pronto = resultado?.parecerDaFalsa === 'CONTRADITO';
  return (
    <section aria-labelledby="titulo-ensaio">
      <h3 id="titulo-ensaio">Ensaio da apresentação</h3>
      <p>
        Tira do grafo e da fila o nascimento de Ricardo III no castelo, devolve à fila a proposta falsa de
        Eduardo IV e deixa a IA no Sonnet, com a auditoria automática desligada.
      </p>
      <div className="acoes">
        {confirmando ? (
          <>
            <button type="button" className="botao-perigo" onClick={confirmar} disabled={envio.enviando}>Sim, voltar</button>
            <button type="button" onClick={() => setConfirmando(false)} disabled={envio.enviando}>Cancelar</button>
          </>
        ) : (
          <button type="button" onClick={() => { envio.limpar(); setResultado(null); setConfirmando(true); }}>
            Voltar ao ponto de apresentar
          </button>
        )}
      </div>
      {resultado && (
        <div className={`status ${pronto ? 'status-sucesso' : 'status-aviso'}`} role="status">
          {pronto
            ? 'Tudo pronto para apresentar.'
            : 'Quase pronto: a proposta falsa está sem o parecer “Contradito”. Na fila, clique em “Auditar de novo” nela.'}
        </div>
      )}
      {envio.erro && <MensagemErro erro={envio.erro} />}
    </section>
  );
}
