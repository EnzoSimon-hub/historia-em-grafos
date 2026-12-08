import { Fragment } from 'react';
import { Link } from 'react-router';

/* Migalhas de pão: Personagens › Henrique VII. O último item é a página atual. */
export function Trilha({ itens }) {
  return (
    <nav aria-label="Trilha de navegação">
      <ul className="legenda">
        {itens.map((item, indice) => (
          <Fragment key={item.rotulo}>
            {indice > 0 && <li aria-hidden="true">›</li>}
            <li>{item.para ? <Link to={item.para}>{item.rotulo}</Link> : <small>{item.rotulo}</small>}</li>
          </Fragment>
        ))}
      </ul>
    </nav>
  );
}