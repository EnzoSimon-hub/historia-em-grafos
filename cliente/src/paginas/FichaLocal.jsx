import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import * as locais from '../api/locais';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { useAvisos } from '../contexto/Avisos';
import { useSessao } from '../contexto/Sessao';
import { Trilha } from '../componentes/Trilha';
import { Carregando } from '../componentes/Carregando';
import { FalhaDaConsulta } from '../componentes/FalhaDaConsulta';
import { ConfirmarExclusao } from '../componentes/ConfirmarExclusao';
import { Conexoes } from '../componentes/Conexoes';

/* Visualizar um local: atributos, fonte e conexões. Qualquer conta propõe edição; confiável e curador excluem. */
export function FichaLocal() {
  const { id } = useParams();
  const { usuario, podePublicar } = useSessao();
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { dados: local, carregando, erro, recarregar } = useRecurso(() => locais.buscar(id), [id]);
  const [confirmando, setConfirmando] = useState(false);
  const exclusao = useEnvio(async (idExcluido) => {
    await locais.remover(idExcluido);
    return true;
  });

  async function excluir() {
    if (await exclusao.enviar(id)) {
      avisar('Local excluído.');
      navegar('/locais');
    }
  }

  return (
    <>
      <Trilha itens={[{ rotulo: 'Locais', para: '/locais' }, { rotulo: local?.nome ?? 'Local' }]} />

      {carregando && !local && <Carregando texto="Carregando local…" />}
      <FalhaDaConsulta erro={erro} textoNaoEncontrado="Local não encontrado." voltarPara="/locais"
                       aoTentarDeNovo={recarregar} />

      {local && (
        <article className="ficha">
          <header className="barra">
            <div>
              <span className="etiqueta etiqueta-local">Local{local.tipo && ` · ${local.tipo}`}</span>
              <h2>{local.nome}</h2>
            </div>
            {usuario && (
              <div className="acoes" style={{ marginTop: 0 }}>
                <Link className="botao" to={`/locais/${local.id}/editar`}>Editar</Link>
                {podePublicar && (<button type="button" className="botao-perigo" onClick={() => { exclusao.limpar(); setConfirmando(true); }}>Excluir</button>)}
              </div>
            )}
          </header>

          <section aria-labelledby="titulo-atributos">
            <h3 id="titulo-atributos">Atributos</h3>
            <dl className="atributos">
              <dt>Nome</dt>
              <dd>{local.nome}</dd>
              <dt>Tipo</dt>
              <dd>{local.tipo ?? '—'}</dd>
              <dt>Descrição</dt>
              <dd>{local.descricao ?? '—'}</dd>
              <dt>Identificador</dt>
              <dd><small>{local.id}</small></dd>
              <dt>Fonte</dt>
              <dd>{local.fonte ?? <small>fonte não informada</small>}</dd>
              <dt>Registrado por</dt>
              <dd>{local.autor ?? '—'}</dd>
            </dl>
          </section>

          <Conexoes entidadeId={local.id} />
        </article>
      )}

      <ConfirmarExclusao
        aberto={confirmando}
        titulo={`Excluir ${local?.nome}?`}
        texto="As relações ligadas a ele também serão apagadas."
        aoConfirmar={excluir}
        aoCancelar={() => setConfirmando(false)}
        enviando={exclusao.enviando}
        erro={exclusao.erro}
      />
    </>
  );
}
