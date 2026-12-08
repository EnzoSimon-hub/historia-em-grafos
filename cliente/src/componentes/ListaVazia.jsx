export function ListaVazia({ texto, children }) {
  return (
    <div className="vazio">
      <p>{texto}</p>
      {children}
    </div>
  );
}