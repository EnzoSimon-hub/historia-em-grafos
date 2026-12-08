import { Link } from 'react-router';
import * as grafo from '../api/grafo';
import { useRecurso } from '../hooks/useRecurso';
import { NumerosDoAcervo } from '../componentes/NumerosDoAcervo';
import { Carregando } from '../componentes/Carregando';
import { MensagemErro } from '../componentes/MensagemErro';

/* Página inicial (a do site antigo, web/index.html): o que é o projeto, o tamanho do acervo e por onde começar. */
export function Inicio() {
  const { dados, carregando, erro, recarregar } = useRecurso(() => grafo.buscar(), []);

  return (
    <>
      <section aria-labelledby="titulo-inicio">
        <h2 id="titulo-inicio">O acervo como uma rede, não como uma lista</h2>
        <p>
          A História é ensinada de forma linear — linhas do tempo, textos corridos, tabelas. Esse formato esconde
          justamente o que lhe dá sentido: a teia de relações entre pessoas, acontecimentos e lugares.
        </p>
        <p>
          História em Grafos registra não apenas os fatos, mas as ligações entre eles. Perguntas como “quais eventos
          foram causados por esta batalha?” ou “quem são os descendentes deste governante?” deixam de exigir
          cruzamento manual de fontes e passam a ser respondidas por navegação visual.
        </p>
      </section>

      <section aria-labelledby="titulo-numeros">
        <h3 id="titulo-numeros">Acervo em números</h3>
        {carregando && !dados && <Carregando texto="Carregando números do acervo…" />}
        {erro && <MensagemErro erro={erro} aoTentarDeNovo={recarregar} />}
        {dados && <NumerosDoAcervo grafo={dados} />}
      </section>

      <section aria-labelledby="titulo-comecar">
        <h3 id="titulo-comecar">Por onde começar</h3>
        <ul className="grade">
          <Atalho para="/grafo" titulo="Grafo de Conexões" etiqueta="Consulta pública">
            Veja o acervo inteiro como uma rede navegável: os nós são personagens, eventos e locais; as arestas, as relações.
          </Atalho>
          <Atalho para="/personagens" titulo="Listagem de Personagens" etiqueta="Consulta pública">
            Percorra as pessoas históricas registradas e abra a ficha de cada uma, com todas as conexões.
          </Atalho>
          <Atalho para="/painel" titulo="Painel do Curador" etiqueta="Ações para o curador">
            Números, tabela de entidades e, para o curador, cadastro, edição, exclusão e novas relações.
          </Atalho>
        </ul>
      </section>
    </>
  );
}

function Atalho({ para, titulo, etiqueta, children }) {
  return (
    <li>
      <article>
        <header>
          <span className="etiqueta">{etiqueta}</span>
          <h3><Link to={para}>{titulo}</Link></h3>
        </header>
        <p><small>{children}</small></p>
      </article>
    </li>
  );
}
