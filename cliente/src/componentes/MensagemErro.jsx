/* Falha de comunicação ou da API, com a opção de tentar de novo. */
export function MensagemErro({ erro, aoTentarDeNovo }) {
  const mensagem = erro?.mensagem ?? erro?.message ?? 'Algo deu errado.';
  return (
    <div className="status status-erro" role="alert">
      <p>{mensagem}</p>
      {aoTentarDeNovo && <button type="button" onClick={aoTentarDeNovo}>Tentar de novo</button>}
    </div>
  );
}