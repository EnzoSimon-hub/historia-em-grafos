import { Link, useSearchParams } from 'react-router';
import * as locais from '../api/locais';
import { useRecurso } from '../hooks/useRecurso';
import { useSessao } from '../contexto/Sessao';
import { BuscaPorNome } from '../componentes/BuscaPorNome';
import { Carregando } from '../componentes/Carregando';
import { MensagemErro } from '../componentes/MensagemErro';
import { ListaVazia } from '../componentes/ListaVazia';
import { CartaoLocal } from '../componentes/CartaoLocal';

export function ListaLocais() {
  const { curador } = useSessao();
  const [parametros, setParametros] = useSearchParams();
  const nome = parametros.get('nome') ?? '';
  const { dados, carregando, erro, recarregar } = useRecurso(() => locais.listar(nome), [nome]);

  const buscar = (texto) => setParametros(texto ? { nome: texto } : {});

  return (
    <>
      <div className="barra">
        <h2>Locais</h2>
        {curador && (
          <div className="acoes" style={{ marginTop: 0 }}>
            <Link className="botao botao-principal" to="/locais/novo">+ Novo local</Link>
          </div>
        )}
      </div>

      <BuscaPorNome rotulo="Buscar por nome" valorInicial={nome} aoBuscar={buscar} exemplo="Ex.: York" />

      <section aria-labelledby="titulo-resultados">
        <h3 id="titulo-resultados">{nome ? `Locais com “${nome}” no nome` : 'Locais no acervo'}</h3>

        {carregando && !dados && <Carregando texto="Carregando locais…" />}
        {erro && <MensagemErro erro={erro} aoTentarDeNovo={recarregar} />}
        {dados?.length === 0 && (
          <ListaVazia texto="Nenhum local encontrado.">
            {nome && <button type="button" onClick={() => buscar('')}>Mostrar todos</button>}
          </ListaVazia>
        )}
        {dados?.length > 0 && (
          <ul className="grade">
            {dados.map((local) => <CartaoLocal key={local.id} local={local} />)}
          </ul>
        )}
      </section>
    </>
  );
}