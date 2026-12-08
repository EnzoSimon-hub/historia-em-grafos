import { contarAcervo } from '../dominio/entidades';

/* Os quatro totais do acervo, calculados do grafo. Usado no início e no painel. */
export function NumerosDoAcervo({ grafo }) {
  const totais = contarAcervo(grafo);
  const cartoes = [
    ['Personagens', totais.Personagem], ['Eventos', totais.Evento], ['Locais', totais.Local], ['Relações', totais.relacoes]
  ];
  return (
    <dl className="numeros">
      {cartoes.map(([rotulo, valor]) => (
        <div key={rotulo}><dt>{rotulo}</dt><dd>{valor}</dd></div>
      ))}
    </dl>
  );
}
