import { Link } from 'react-router';

export function NaoEncontrada() {
  return (
    <div className="vazio">
      <h2>Página não encontrada</h2>
      <p>O endereço digitado não corresponde a nenhuma tela do acervo.</p>
      <Link className="botao" to="/personagens">Voltar para Personagens</Link>
    </div>
  );
}