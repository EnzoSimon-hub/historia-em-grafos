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

/* Nome do modelo que julgou; um id fora da lista aparece como veio. */
const MODELO = {
  'claude-haiku-5-5': 'Claude Haiku 5.5',
  'claude-sonnet-5-5': 'Claude Sonnet 5.5',
  'claude-opus-5-5': 'Claude Opus 5.5'
};

export function ParecerDaIa({ parecer }) {
  if (!parecer) {
    return <div className="parecer parecer-auditando"><strong>Auditando…</strong></div>;
  }
  return (
    <div className={`parecer parecer-${parecer.veredito.toLowerCase()}`}>
      <strong>{TITULO[parecer.veredito] ?? parecer.veredito}</strong>
      {parecer.explicacao && <p>{parecer.explicacao}</p>}
      {parecer.modelo && <small>Julgado por {MODELO[parecer.modelo] ?? parecer.modelo}</small>}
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
