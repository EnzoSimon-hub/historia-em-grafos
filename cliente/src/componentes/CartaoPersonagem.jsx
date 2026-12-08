import { Link } from 'react-router';
import { Ano } from './Ano';

/* Um personagem na grade da listagem (mesmo cartão das Etapas 04–05). */
export function CartaoPersonagem({ personagem }) {
  return (
    <li>
      <article>
        <header>
          {personagem.dinastia
            ? <span className="etiqueta" data-dinastia={personagem.dinastia}>{personagem.dinastia}</span>
            : <span className="etiqueta">Sem dinastia</span>}
          <h3><Link to={`/personagens/${personagem.id}`}>{personagem.nome}</Link></h3>
        </header>
        <dl className="atributos">
          <dt>Nascimento</dt>
          <dd><Ano valor={personagem.nascimento} /></dd>
          <dt>Morte</dt>
          <dd><Ano valor={personagem.morte} /></dd>
        </dl>
        {personagem.regiao && (
          <footer><span className="selo">{personagem.regiao}</span></footer>
        )}
      </article>
    </li>
  );
}