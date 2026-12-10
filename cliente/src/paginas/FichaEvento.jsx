import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import * as eventos from '../api/eventos';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { useAvisos } from '../contexto/Avisos';
import { useSessao } from '../contexto/Sessao';
import { Trilha } from '../componentes/Trilha';
import { Carregando } from '../componentes/Carregando';
import { Conexoes } from '../componentes/Conexoes';
import { FalhaDaConsulta } from '../componentes/FalhaDaConsulta';
import { ConfirmarExclusao } from '../componentes/ConfirmarExclusao';

/* Visualizar um evento e suas conexões (inclusive quem participou dele). */
export function FichaEvento() {
  const { id } = useParams();
  const { usuario, podePublicar } = useSessao();
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { dados: evento, carregando, erro, recarregar } = useRecurso(() => eventos.buscar(id), [id]);
  const [confirmando, setConfirmando] = useState(false);
  const exclusao = useEnvio(async (idExcluido) => {
    await eventos.remover(idExcluido);
    return true;
  });

  async function excluir() {
    if (await exclusao.enviar(id)) {
      avisar('Evento excluído.');
      navegar('/eventos');
    }
  }

  return (
    <>
      <Trilha itens={[{ rotulo: 'Eventos', para: '/eventos' }, { rotulo: evento?.nome ?? 'Evento' }]} />

      {carregando && !evento && <Carregando texto="Carregando evento…" />}
      <FalhaDaConsulta erro={erro} textoNaoEncontrado="Evento não encontrado." voltarPara="/eventos"
                       aoTentarDeNovo={recarregar} />

      {evento && (
        <article className="ficha">
          <header className="barra">
            <div>
              <span className="etiqueta">Evento</span>
              <h2>{evento.nome}</h2>
            </div>
            {usuario && (
              <div className="acoes" style={{ marginTop: 0 }}>
                <Link className="botao" to={`/eventos/${evento.id}/editar`}>Editar</Link>
                {podePublicar && (<button type="button" className="botao-perigo" onClick={() => { exclusao.limpar(); setConfirmando(true); }}>Excluir</button>)}
              </div>
            )}
          </header>

          <section aria-labelledby="titulo-atributos">
            <h3 id="titulo-atributos">Atributos</h3>
            <dl className="atributos">
              <dt>Nome</dt>
              <dd>{evento.nome}</dd>
              <dt>Data</dt>
              <dd>{evento.data ?? '—'}</dd>
              <dt>Descrição</dt>
              <dd>{evento.descricao ?? '—'}</dd>
              <dt>Identificador</dt>
              <dd><small>{evento.id}</small></dd>
              <dt>Fonte</dt>
              <dd>{evento.fonte ?? <small>fonte não informada</small>}</dd>
              <dt>Registrado por</dt>
              <dd>{evento.autor ?? '—'}</dd>
            </dl>
          </section>

          <Conexoes entidadeId={evento.id} />
        </article>
      )}

      <ConfirmarExclusao
        aberto={confirmando}
        titulo={`Excluir ${evento?.nome}?`}
        texto="As relações ligadas a ele também serão apagadas."
        aoConfirmar={excluir}
        aoCancelar={() => setConfirmando(false)}
        enviando={exclusao.enviando}
        erro={exclusao.erro}
      />
    </>
  );
}
