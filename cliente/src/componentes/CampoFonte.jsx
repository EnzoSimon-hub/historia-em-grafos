import { Campo } from './Campo';
import { MAXIMO_FONTE } from '../validacao/regras';

/*
 * De onde veio a informação. Obrigatória para novato e confiável (o curador
 * pode deixar em branco): é o que permite a qualquer um conferir depois.
 */
export function CampoFonte({ prefixo, valor, aoAlterar, erro, obrigatoria }) {
  return (
    <fieldset>
      <legend>Fonte</legend>
      <Campo id={`${prefixo}-fonte`} rotulo="Fonte" obrigatorio={obrigatoria} erro={erro}
             ajuda="Livro, artigo ou site de onde veio a informação. Ex.: Ives, E. The Life and Death of Anne Boleyn (2004).">
        <input type="text" maxLength={MAXIMO_FONTE} value={valor} onChange={aoAlterar} />
      </Campo>
    </fieldset>
  );
}
