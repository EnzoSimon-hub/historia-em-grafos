/*
 * O parecer da IA auditora: uma categoria, a explicação e as afirmações do
 * Wikidata que a sustentam, cada uma com link para conferir. Nunca uma nota.
 */
const TITULO = {
  CONFIRMADO: 'Confirmado pelo Wikidata',
  CONTRADITO: 'Contradito pelo Wikidata',
  SEM_DADOS: 'Sem dados no Wikidata',
  INDISPONIVEL: 'Auditoria indisponível'
};

export function ParecerDaIa({ parecer }) {
  if (!parecer) {
    return <div className="parecer parecer-auditando"><strong>Auditando…</strong></div>;
  }
  return (
    <div className={`parecer parecer-${parecer.veredito.toLowerCase()}`}>
      <strong>{TITULO[parecer.veredito] ?? parecer.veredito}</strong>
      {parecer.explicacao && <p>{parecer.explicacao}</p>}
      {parecer.evidencias?.length > 0 && (
        <ul className="evidencias">
          {parecer.evidencias.map((e) => (
            <li key={e.id}>
              <span className="evidencia-id">{e.id}</span>{' '}
              <a href={e.url} target="_blank" rel="noreferrer">{e.afirmacao}</a>
              {e.referencia && <small> · fonte no Wikidata: {e.referencia}</small>}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
