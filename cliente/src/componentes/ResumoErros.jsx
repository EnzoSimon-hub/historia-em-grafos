/* Mensagem geral no topo do formulário: erros de validação ou falha da API. */
export function ResumoErros({ temErroDeCampo, erroGeral }) {
  const mensagem = temErroDeCampo ? 'Corrija os campos destacados.' : erroGeral?.mensagem ?? erroGeral?.message;
  if (!mensagem) return null;
  return <div className="status status-erro" role="alert">{mensagem}</div>;
}

/** O erro da API só vai para o resumo quando não veio campo a campo (409, 503, corpo inválido...). */
export function erroSemCampos(erro) {
  if (!erro) return null;
  return Object.keys(erro.campos ?? {}).length > 0 ? null : erro;
}