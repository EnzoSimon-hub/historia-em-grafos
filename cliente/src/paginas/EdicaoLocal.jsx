import { useNavigate, useParams } from 'react-router';
import * as locais from '../api/locais';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { ENVIADO_PARA_REVISAO, gravar } from '../api/escrita';
import { useSessao } from '../contexto/Sessao';
import { useAvisos } from '../contexto/Avisos';
import { Trilha } from '../componentes/Trilha';
import { Carregando } from '../componentes/Carregando';
import { FalhaDaConsulta } from '../componentes/FalhaDaConsulta';
import { FormularioLocal } from '../componentes/FormularioLocal';
import { erroSemCampos } from '../componentes/ResumoErros';
import { valoresDoLocal } from '../validacao/regras';

/* /locais/novo cria; /locais/:id/editar altera. */
export function EdicaoLocal() {
  const { id } = useParams();
  return id ? <EditarLocal id={id} /> : <NovoLocal />;
}

function NovoLocal() {
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { papel } = useSessao();
  const envio = useEnvio((entrada) => gravar(papel, 'CRIAR_LOCAL', { dados: entrada }));

  async function salvar(entrada) {
    const resultado = await envio.enviar(entrada);
    if (!resultado) return;
    if (resultado.enviadaParaRevisao) {
      avisar(ENVIADO_PARA_REVISAO);
      navegar('/minhas-contribuicoes');
      return;
    }
    avisar('Local criado.');
    navegar(`/locais/${resultado.resposta.id}`);
  }

  return (
    <>
      <Trilha itens={[{ rotulo: 'Locais', para: '/locais' }, { rotulo: 'Novo local' }]} />
      <div className="barra"><h2>Novo local</h2></div>
      <FormularioLocal
        aoEnviar={salvar}
        enviando={envio.enviando}
        errosDoServidor={envio.errosDeCampo}
        erroGeral={erroSemCampos(envio.erro)}
        rotuloEnviar={papel === 'NOVATO' ? 'Enviar para revisão' : 'Salvar local'}
        fonteObrigatoria={papel !== 'CURADOR'}
        destinoCancelar="/locais"
      />
    </>
  );
}

function EditarLocal({ id }) {
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { dados: local, carregando, erro, recarregar } = useRecurso(() => locais.buscar(id), [id]);
  const { papel } = useSessao();
  const envio = useEnvio((entrada) => gravar(papel, 'EDITAR_LOCAL', { alvo: id, dados: entrada }));

  async function salvar(entrada) {
    const resultado = await envio.enviar(entrada);
    if (!resultado) return;
    if (resultado.enviadaParaRevisao) {
      avisar(ENVIADO_PARA_REVISAO);
      navegar('/minhas-contribuicoes');
      return;
    }
    avisar('Local atualizado.');
    navegar(`/locais/${id}`);
  }

  return (
    <>
      <Trilha itens={[
        { rotulo: 'Locais', para: '/locais' },
        { rotulo: local?.nome ?? 'Local', para: `/locais/${id}` },
        { rotulo: 'Editar' }
      ]} />

      {carregando && !local && <Carregando texto="Carregando local…" />}
      <FalhaDaConsulta erro={erro} textoNaoEncontrado="Local não encontrado." voltarPara="/locais"
                       aoTentarDeNovo={recarregar} />

      {local && (
        <>
          <div className="barra"><h2>Editar {local.nome}</h2></div>
          <FormularioLocal
            inicial={valoresDoLocal(local)}
            aoEnviar={salvar}
            enviando={envio.enviando}
            errosDoServidor={envio.errosDeCampo}
            erroGeral={erroSemCampos(envio.erro)}
            rotuloEnviar={papel === 'NOVATO' ? 'Enviar para revisão' : 'Salvar alterações'}
            fonteObrigatoria={papel !== 'CURADOR'}
            destinoCancelar={`/locais/${id}`}
          />
        </>
      )}
    </>
  );
}