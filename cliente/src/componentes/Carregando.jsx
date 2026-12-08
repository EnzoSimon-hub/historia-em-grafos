export function Carregando({ texto = 'Carregando…' }) {
  return <p className="status status-carregando" role="status">{texto}</p>;
}