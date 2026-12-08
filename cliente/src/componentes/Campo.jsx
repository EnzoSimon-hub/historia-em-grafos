import { cloneElement } from 'react';

/*
 * Rótulo + controle + ajuda + erro, no padrão .campo do estilo.css.
 * O controle (input, select, textarea) chega como filho e recebe o id e os
 * atributos de acessibilidade que o ligam à ajuda e ao erro.
 */
export function Campo({ id, rotulo, obrigatorio = false, ajuda, erro, children }) {
  const idAjuda = ajuda ? `ajuda-${id}` : null;
  const idErro = erro ? `erro-${id}` : null;
  const descricao = [idAjuda, idErro].filter(Boolean).join(' ') || undefined;

  return (
    <div className="campo">
      <label htmlFor={id}>
        {rotulo}
        {obrigatorio && <> <span className="obrigatorio" aria-hidden="true">*</span></>}
      </label>
      {cloneElement(children, {
        id,
        'aria-invalid': erro ? 'true' : undefined,
        'aria-describedby': descricao
      })}
      {ajuda && <small className="ajuda" id={idAjuda}>{ajuda}</small>}
      {erro && <small className="erro" id={idErro}>{erro}</small>}
    </div>
  );
}