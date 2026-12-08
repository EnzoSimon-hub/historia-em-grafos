import { Link, useSearchParams } from 'react-router';
import * as personagens from '../api/personagens';
import { useRecurso } from '../hooks/useRecurso';
import { useSessao } from '../contexto/Sessao';
import { BuscaPorNome } from '../componentes/BuscaPorNome';
import { Carregando } from '../componentes/Carregando';
import { MensagemErro } from '../componentes/MensagemErro';
import { ListaVazia } from '../componentes/ListaVazia';
import { CartaoPersonagem } from '../componentes/CartaoPersonagem';

/* Consulta: a busca fica na URL (?nome=), então recarregar a página ou usar
   o botão Voltar mantém o filtro, e cada busca é uma nova chamada à API. */
export function ListaPersonagens() {
  const { curador } = useSessao();
  const [parametros, setParametros] = useSearchParams();
  const nome = parametros.get('nome') ?? '';
  const { dados, carregando, erro, recarregar } = useRecurso(() => personagens.listar(nome), [nome]);

  const buscar = (texto) => setParametros(texto ? { nome: texto } : {});

  return (
    <>
      <div className="barra">
        <h2>Personagens</h2>
        {curador && (
          <div className="acoes" style={{ marginTop: 0 }}>
            <Link className="botao botao-principal" to="/personagens/novo">+ Novo personagem</Link>
          </div>
        )}
      </div>

      <BuscaPorNome rotulo="Buscar por nome" valorInicial={nome} aoBuscar={buscar} exemplo="Ex.: Henrique" />

      <section aria-labelledby="titulo-resultados">
        <h3 id="titulo-resultados">{nome ? `Personagens com “${nome}” no nome` : 'Personagens no acervo'}</h3>

        {carregando && !dados && <Carregando texto="Carregando personagens…" />}
        {erro && <MensagemErro erro={erro} aoTentarDeNovo={recarregar} />}
        {dados?.length === 0 && (
          <ListaVazia texto="Nenhum personagem encontrado.">
            {nome && <button type="button" onClick={() => buscar('')}>Mostrar todos</button>}
          </ListaVazia>
        )}
        {dados?.length > 0 && (
          <ul className="grade">
            {dados.map((personagem) => <CartaoPersonagem key={personagem.id} personagem={personagem} />)}
          </ul>
        )}
      </section>
    </>
  );
}