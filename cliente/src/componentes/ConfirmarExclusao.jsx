import { useEffect, useId, useRef } from 'react';
import { MensagemErro } from './MensagemErro';

/*
 * Pergunta antes de excluir, num <dialog> modal do próprio navegador.
 * Enquanto a exclusão está em andamento o botão fica desabilitado, para um
 * clique duplo não mandar dois DELETE.
 */
export function ConfirmarExclusao({
  aberto, titulo, texto, aoConfirmar, aoCancelar, enviando = false, erro = null,
  rotuloConfirmar = 'Excluir', rotuloEnviando = 'Excluindo…'
}) {
  const dialogo = useRef(null);
  const idTitulo = useId();

  useEffect(() => {
    const elemento = dialogo.current;
    if (aberto && elemento && !elemento.open) elemento.showModal();
  }, [aberto]);

  if (!aberto) return null;

  return (
    <dialog
      ref={dialogo}
      className="dialogo"
      aria-labelledby={idTitulo}
      onCancel={(evento) => { evento.preventDefault(); if (!enviando) aoCancelar(); }}
    >
      <h3 id={idTitulo}>{titulo}</h3>
      <p>{texto}</p>
      {erro && <MensagemErro erro={erro} />}
      <div className="acoes">
        <button type="button" className="botao-perigo" onClick={aoConfirmar} disabled={enviando}>
          {enviando ? rotuloEnviando : rotuloConfirmar}
        </button>
        <button type="button" onClick={aoCancelar} disabled={enviando}>Cancelar</button>
      </div>
    </dialog>
  );
}