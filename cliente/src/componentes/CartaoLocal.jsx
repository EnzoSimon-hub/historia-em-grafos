import { Link } from 'react-router';

/* Um local na grade da listagem. */
export function CartaoLocal({ local }) {
  return (
    <li>
      <article>
        <header>
          <span className="etiqueta etiqueta-local">Local</span>
          <h3><Link to={`/locais/${local.id}`}>{local.nome}</Link></h3>
        </header>
        <p><small>{local.tipo ?? 'Tipo não informado'}</small></p>
      </article>
    </li>
  );
}
