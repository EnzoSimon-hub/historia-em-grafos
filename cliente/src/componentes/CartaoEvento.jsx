import { Link } from 'react-router';

/* Um evento na grade da listagem. */
export function CartaoEvento({ evento }) {
  return (
    <li>
      <article>
        <header>
          <span className="etiqueta">Evento</span>
          <h3><Link to={`/eventos/${evento.id}`}>{evento.nome}</Link></h3>
        </header>
        <p><small>{evento.data ?? 'Data desconhecida'}</small></p>
      </article>
    </li>
  );
}