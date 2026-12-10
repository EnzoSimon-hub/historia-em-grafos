import { useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import * as grafoApi from '../api/grafo';
import { useRecurso } from '../hooks/useRecurso';
import { ESPECIES, rotaDa } from '../dominio/entidades';
import { textoDaFonte } from '../dominio/conexoes';
import { paraElementos } from '../grafo/elementos';
import { Grafo } from '../componentes/Grafo';
import { Carregando } from '../componentes/Carregando';
import { MensagemErro } from '../componentes/MensagemErro';
import { ListaVazia } from '../componentes/ListaVazia';

const PLURAL = { Personagem: 'Personagens', Evento: 'Eventos', Local: 'Locais' };
const ROTULO_DO_ATRIBUTO = {
  fonte: 'Fonte',
  autor: 'Registrado por',
  dinastia: 'Dinastia', nascimento: 'Nascimento', morte: 'Morte', regiao: 'Região',
  data: 'Data', tipo: 'Tipo', descricao: 'Descrição'
};
const DINASTIAS = ['Casa Tudor', 'Casa York', 'Casa Plantageneta', 'Casa Stuart'];

/*
 * /grafo — o acervo inteiro como rede (proposta 7.3). As espécies ocultas
 * ficam na URL (?ocultar=Local,Evento), como a busca das listas. Tocar num nó
 * ou aresta mostra os detalhes ao lado; a mesma rede aparece em texto abaixo
 * do desenho, para quem não enxerga o canvas.
 */
export function TelaGrafo() {
  const { dados, carregando, erro, recarregar } = useRecurso(() => grafoApi.buscar(), []);
  const [parametros, setParametros] = useSearchParams();
  const [escolhido, setEscolhido] = useState(null);

  const textoOcultas = parametros.get('ocultar') ?? '';
  const ocultas = useMemo(() => textoOcultas.split(',').filter((e) => ESPECIES.includes(e)), [textoOcultas]);
  const elementos = useMemo(() => (dados ? paraElementos(dados, ocultas) : { nos: [], arestas: [] }), [dados, ocultas]);
  const nomes = useMemo(() => new Map((dados?.nos ?? []).map((no) => [no.id, no.nome])), [dados]);
  const { arestas } = elementos;
  const linha = ({ from, tipo, to }) => `${nomes.get(from)} ${tipo} → ${nomes.get(to)}`;

  function alternar(especie) {
    const novas = ocultas.includes(especie) ? ocultas.filter((e) => e !== especie) : [...ocultas, especie];
    setParametros(novas.length ? { ocultar: novas.join(',') } : {}, { replace: true });
    setEscolhido(null);
  }

  return (
    <>
      <div className="barra"><h2>Grafo de conexões</h2></div>

      <fieldset className="filtro-grafo">
        <legend>Mostrar</legend>
        {ESPECIES.map((especie) => (
          <label key={especie}>
            <input type="checkbox" checked={!ocultas.includes(especie)} onChange={() => alternar(especie)} />
            {' '}{PLURAL[especie]}
          </label>
        ))}
      </fieldset>
      <Legenda />

      {carregando && !dados && <Carregando texto="Carregando grafo…" />}
      {erro && <MensagemErro erro={erro} aoTentarDeNovo={recarregar} />}
      {dados?.nos.length === 0 && <ListaVazia texto="O acervo está vazio." />}

      {dados?.nos.length > 0 && (
        <div className="grafo-tela">
          {elementos.nos.length > 0
            ? <Grafo elementos={elementos} aoEscolher={setEscolhido} />
            : <p className="grafo-aviso">Nenhuma espécie selecionada.</p>}
          <aside aria-label="Detalhes" className="grafo-detalhes">
            <Detalhes escolhido={escolhido} dados={dados} linha={linha} />
          </aside>
        </div>
      )}

      {dados?.nos.length > 0 && (
        <details className="grafo-texto">
          <summary>Relações em texto ({arestas.length})</summary>
          <ul className="conexoes">
            {arestas.map((aresta) => <li key={aresta.id}>{linha(aresta)}</li>)}
          </ul>
        </details>
      )}
    </>
  );
}

function Detalhes({ escolhido, dados, linha }) {
  if (escolhido?.grupo === 'no') {
    const no = dados.nos.find((n) => n.id === escolhido.dados.id);
    if (!no) return null;
    const atributos = Object.entries(no.atributos ?? {}).filter(([, valor]) => valor !== null && valor !== '');
    return (
      <div>
        <span className="etiqueta">{no.entidade}</span>
        <h3>{no.nome}</h3>
        <dl className="atributos">
          {atributos.map(([chave, valor]) => (
            <div key={chave}><dt>{ROTULO_DO_ATRIBUTO[chave] ?? chave}</dt><dd>{valor}</dd></div>
          ))}
        </dl>
        <Link className="botao" to={rotaDa(no)}>Abrir ficha</Link>
      </div>
    );
  }
  if (escolhido?.grupo === 'aresta') {
    return (
      <div>
        <span className="etiqueta">Relação</span>
        <p>{linha(escolhido.dados)}</p>
        <p><small>{escolhido.dados.descricao ?? 'Sem descrição.'}</small></p>
        <p><small>{textoDaFonte(escolhido.dados)}</small></p>
      </div>
    );
  }
  return <p><small>Clique num nó ou numa aresta para ver os detalhes.</small></p>;
}

function Legenda() {
  return (
    <ul className="legenda" aria-label="Legenda">
      {DINASTIAS.map((dinastia) => (
        <li key={dinastia}><span className="amostra" data-dinastia={dinastia} /> {dinastia}</li>
      ))}
      <li><span className="amostra" /> Outra dinastia</li>
      <li><span className="amostra amostra-evento" /> Evento</li>
      <li><span className="amostra amostra-local" /> Local</li>
    </ul>
  );
}
