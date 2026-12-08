import { useEffect, useId, useState } from 'react';

/* Campo de busca por nome. Quem usa decide o que fazer com o texto (aoBuscar). */
export function BuscaPorNome({ rotulo = 'Buscar por nome', valorInicial = '', aoBuscar, exemplo }) {
  const [texto, setTexto] = useState(valorInicial);
  const id = useId();

  /* A busca vive na URL: "Mostrar todos" ou o botão Voltar mudam o valor de fora. */
  useEffect(() => { setTexto(valorInicial); }, [valorInicial]);

  function buscar(evento) {
    evento.preventDefault();
    aoBuscar(texto.trim());
  }

  function limpar() {
    setTexto('');
    aoBuscar('');
  }

  return (
    <search>
      <form role="search" onSubmit={buscar} noValidate>
        <div className="campo">
          <label htmlFor={id}>{rotulo}</label>
          <input
            type="search"
            id={id}
            maxLength={60}
            autoComplete="off"
            placeholder={exemplo}
            value={texto}
            onChange={(evento) => setTexto(evento.target.value)}
          />
        </div>
        <div className="acoes" style={{ marginTop: 0 }}>
          <button type="submit">Buscar</button>
          {(texto || valorInicial) && <button type="button" onClick={limpar}>Limpar</button>}
        </div>
      </form>
    </search>
  );
}