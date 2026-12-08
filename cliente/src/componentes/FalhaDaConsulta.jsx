import { Link } from 'react-router';
import { ListaVazia } from './ListaVazia';
import { MensagemErro } from './MensagemErro';

/*
 * O que mostrar quando a consulta de uma ficha falha:
 * 404 → "não encontrado" com caminho de volta; outro erro → mensagem com "Tentar de novo".
 */
export function FalhaDaConsulta({ erro, textoNaoEncontrado, voltarPara, aoTentarDeNovo }) {
  if (!erro) return null;
  if (erro.status === 404) {
    return (
      <ListaVazia texto={textoNaoEncontrado}>
        <Link className="botao" to={voltarPara}>Voltar para a lista</Link>
      </ListaVazia>
    );
  }
  return <MensagemErro erro={erro} aoTentarDeNovo={aoTentarDeNovo} />;
}