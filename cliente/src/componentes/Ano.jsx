/* Ano de nascimento/morte; negativo é antes de Cristo; ausente vira travessão. */
export function Ano({ valor }) {
  if (valor === null || valor === undefined) return '—';
  return <time dateTime={String(valor)}>{valor < 0 ? `${-valor} a.C.` : valor}</time>;
}