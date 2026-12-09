import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router';
import * as personagens from '../api/personagens';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { useAvisos } from '../contexto/Avisos';
import { useSessao } from '../contexto/Sessao';
import { Trilha } from '../componentes/Trilha';
import { Carregando } from '../componentes/Carregando';
import { FalhaDaConsulta } from '../componentes/FalhaDaConsulta';
import { ConfirmarExclusao } from '../componentes/ConfirmarExclusao';
import { Ano } from '../componentes/Ano';
import { Conexoes } from '../componentes/Conexoes';

/* Visualizar: atributos, fonte e conexões. Qualquer conta propõe edição; confiável e curador excluem. */
export function FichaPersonagem() {
  const { id } = useParams();
  const { usuario, podePublicar } = useSessao();
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { dados: personagem, carregando, erro, recarregar } = useRecurso(() => personagens.buscar(id), [id]);
  const [confirmando, setConfirmando] = useState(false);
  const exclusao = useEnvio(async (idExcluido) => {
    await personagens.remover(idExcluido);
    return true;
  });

  async function excluir() {
    if (await exclusao.enviar(id)) {
      avisar('Personagem excluído.');
      navegar('/personagens');
    }
  }

  return (
    <>
      <Trilha itens={[{ rotulo: 'Personagens', para: '/personagens' }, { rotulo: personagem?.nome ?? 'Personagem' }]} />

      {carregando && !personagem && <Carregando texto="Carregando personagem…" />}
      <FalhaDaConsulta erro={erro} textoNaoEncontrado="Personagem não encontrado." voltarPara="/personagens"
                       aoTentarDeNovo={recarregar} />

      {personagem && (
        <article className="ficha">
          <header className="barra">
            <div>
              <span className="etiqueta" data-dinastia={personagem.dinastia ?? undefined}>
                Personagem{personagem.dinastia && ` · ${personagem.dinastia}`}
              </span>
              <h2>{personagem.nome}</h2>
            </div>
            {usuario && (
              <div className="acoes" style={{ marginTop: 0 }}>
                <Link className="botao" to={`/personagens/${personagem.id}/editar`}>Editar</Link>
                {podePublicar && (<button type="button" className="botao-perigo" onClick={() => { exclusao.limpar(); setConfirmando(true); }}>Excluir</button>)}
              </div>
            )}
          </header>

          <section aria-labelledby="titulo-atributos">
            <h3 id="titulo-atributos">Atributos</h3>
            <dl className="atributos">
              <dt>Nome</dt>
              <dd>{personagem.nome}</dd>
              <dt>Dinastia</dt>
              <dd>{personagem.dinastia ?? '—'}</dd>
              <dt>Nascimento</dt>
              <dd><Ano valor={personagem.nascimento} /></dd>
              <dt>Morte</dt>
              <dd><Ano valor={personagem.morte} /></dd>
              <dt>Região</dt>
              <dd>{personagem.regiao ?? '—'}</dd>
              <dt>Identificador</dt>
              <dd><small>{personagem.id}</small></dd>
              <dt>Fonte</dt>
              <dd>{personagem.fonte ?? <small>fonte não informada</small>}</dd>
              <dt>Registrado por</dt>
              <dd>{personagem.autor ?? '—'}</dd>
            </dl>
          </section>

          <Conexoes entidadeId={personagem.id} />

        </article>
      )}

      <ConfirmarExclusao
        aberto={confirmando}
        titulo={`Excluir ${personagem?.nome}?`}
        texto="As relações ligadas a ele também serão apagadas."
        aoConfirmar={excluir}
        aoCancelar={() => setConfirmando(false)}
        enviando={exclusao.enviando}
        erro={exclusao.erro}
      />
    </>
  );
}
