import { useNavigate, useParams } from 'react-router';
import * as eventos from '../api/eventos';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { ENVIADO_PARA_REVISAO, gravar } from '../api/escrita';
import { useSessao } from '../contexto/Sessao';
import { useAvisos } from '../contexto/Avisos';
import { Trilha } from '../componentes/Trilha';
import { Carregando } from '../componentes/Carregando';
import { FalhaDaConsulta } from '../componentes/FalhaDaConsulta';
import { FormularioEvento } from '../componentes/FormularioEvento';
import { erroSemCampos } from '../componentes/ResumoErros';
import { valoresDoEvento } from '../validacao/regras';

/* /eventos/novo cria; /eventos/:id/editar altera. */
export function EdicaoEvento() {
  const { id } = useParams();
  return id ? <EditarEvento id={id} /> : <NovoEvento />;
}

function NovoEvento() {
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { papel } = useSessao();
  const envio = useEnvio((entrada) => gravar(papel, 'CRIAR_EVENTO', { dados: entrada }));

  async function salvar(entrada) {
    const resultado = await envio.enviar(entrada);
    if (!resultado) return;
    if (resultado.enviadaParaRevisao) {
      avisar(ENVIADO_PARA_REVISAO);
      navegar('/minhas-contribuicoes');
      return;
    }
    avisar('Evento criado.');
    navegar(`/eventos/${resultado.resposta.id}`);
  }

  return (
    <>
      <Trilha itens={[{ rotulo: 'Eventos', para: '/eventos' }, { rotulo: 'Novo evento' }]} />
      <div className="barra"><h2>Novo evento</h2></div>
      <FormularioEvento
        aoEnviar={salvar}
        enviando={envio.enviando}
        errosDoServidor={envio.errosDeCampo}
        erroGeral={erroSemCampos(envio.erro)}
        rotuloEnviar={papel === 'NOVATO' ? 'Enviar para revisão' : 'Salvar evento'}
        fonteObrigatoria={papel !== 'CURADOR'}
        destinoCancelar="/eventos"
      />
    </>
  );
}

function EditarEvento({ id }) {
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { dados: evento, carregando, erro, recarregar } = useRecurso(() => eventos.buscar(id), [id]);
  const { papel } = useSessao();
  const envio = useEnvio((entrada) => gravar(papel, 'EDITAR_EVENTO', { alvo: id, dados: entrada }));

  async function salvar(entrada) {
    const resultado = await envio.enviar(entrada);
    if (!resultado) return;
    if (resultado.enviadaParaRevisao) {
      avisar(ENVIADO_PARA_REVISAO);
      navegar('/minhas-contribuicoes');
      return;
    }
    avisar('Evento atualizado.');
    navegar(`/eventos/${id}`);
  }

  return (
    <>
      <Trilha itens={[
        { rotulo: 'Eventos', para: '/eventos' },
        { rotulo: evento?.nome ?? 'Evento', para: `/eventos/${id}` },
        { rotulo: 'Editar' }
      ]} />

      {carregando && !evento && <Carregando texto="Carregando evento…" />}
      <FalhaDaConsulta erro={erro} textoNaoEncontrado="Evento não encontrado." voltarPara="/eventos"
                       aoTentarDeNovo={recarregar} />

      {evento && (
        <>
          <div className="barra"><h2>Editar {evento.nome}</h2></div>
          <FormularioEvento
            inicial={valoresDoEvento(evento)}
            aoEnviar={salvar}
            enviando={envio.enviando}
            errosDoServidor={envio.errosDeCampo}
            erroGeral={erroSemCampos(envio.erro)}
            rotuloEnviar={papel === 'NOVATO' ? 'Enviar para revisão' : 'Salvar alterações'}
            fonteObrigatoria={papel !== 'CURADOR'}
            destinoCancelar={`/eventos/${id}`}
          />
        </>
      )}
    </>
  );
}