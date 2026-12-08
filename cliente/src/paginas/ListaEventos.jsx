import { Link, useSearchParams } from 'react-router';
import * as eventos from '../api/eventos';
import { useRecurso } from '../hooks/useRecurso';
import { useSessao } from '../contexto/Sessao';
import { BuscaPorNome } from '../componentes/BuscaPorNome';
import { Carregando } from '../componentes/Carregando';
import { MensagemErro } from '../componentes/MensagemErro';
import { ListaVazia } from '../componentes/ListaVazia';
import { CartaoEvento } from '../componentes/CartaoEvento';

export function ListaEventos() {
  const { curador } = useSessao();
  const [parametros, setParametros] = useSearchParams();
  const nome = parametros.get('nome') ?? '';
  const { dados, carregando, erro, recarregar } = useRecurso(() => eventos.listar(nome), [nome]);

  const buscar = (texto) => setParametros(texto ? { nome: texto } : {});

  return (
    <>
      <div className="barra">
        <h2>Eventos</h2>
        {curador && (
          <div className="acoes" style={{ marginTop: 0 }}>
            <Link className="botao botao-principal" to="/eventos/novo">+ Novo evento</Link>
          </div>
        )}
      </div>

      <BuscaPorNome rotulo="Buscar por nome" valorInicial={nome} aoBuscar={buscar} exemplo="Ex.: Bosworth" />

      <section aria-labelledby="titulo-resultados">
        <h3 id="titulo-resultados">{nome ? `Eventos com “${nome}” no nome` : 'Eventos no acervo'}</h3>

        {carregando && !dados && <Carregando texto="Carregando eventos…" />}
        {erro && <MensagemErro erro={erro} aoTentarDeNovo={recarregar} />}
        {dados?.length === 0 && (
          <ListaVazia texto="Nenhum evento encontrado.">
            {nome && <button type="button" onClick={() => buscar('')}>Mostrar todos</button>}
          </ListaVazia>
        )}
        {dados?.length > 0 && (
          <ul className="grade">
            {dados.map((evento) => <CartaoEvento key={evento.id} evento={evento} />)}
          </ul>
        )}
      </section>
    </>
  );
}