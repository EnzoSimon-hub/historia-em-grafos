import { useNavigate, useParams } from 'react-router';
import * as personagens from '../api/personagens';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { ENVIADO_PARA_REVISAO, gravar } from '../api/escrita';
import { useSessao } from '../contexto/Sessao';
import { useAvisos } from '../contexto/Avisos';
import { Trilha } from '../componentes/Trilha';
import { Carregando } from '../componentes/Carregando';
import { FalhaDaConsulta } from '../componentes/FalhaDaConsulta';
import { FormularioPersonagem } from '../componentes/FormularioPersonagem';
import { erroSemCampos } from '../componentes/ResumoErros';
import { valoresDoPersonagem } from '../validacao/regras';

/* /personagens/novo cria; /personagens/:id/editar altera. O formulário é o mesmo. */
export function EdicaoPersonagem() {
  const { id } = useParams();
  return id ? <EditarPersonagem id={id} /> : <NovoPersonagem />;
}

function NovoPersonagem() {
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { papel } = useSessao();
  const envio = useEnvio((entrada) => gravar(papel, 'CRIAR_PERSONAGEM', { dados: entrada }));

  async function salvar(entrada) {
    const resultado = await envio.enviar(entrada);
    if (!resultado) return;
    if (resultado.enviadaParaRevisao) {
      avisar(ENVIADO_PARA_REVISAO);
      navegar('/minhas-contribuicoes');
      return;
    }
    avisar('Personagem criado.');
    navegar(`/personagens/${resultado.resposta.id}`);
  }

  return (
    <>
      <Trilha itens={[{ rotulo: 'Personagens', para: '/personagens' }, { rotulo: 'Novo personagem' }]} />
      <div className="barra"><h2>Novo personagem</h2></div>
      <FormularioPersonagem
        aoEnviar={salvar}
        enviando={envio.enviando}
        errosDoServidor={envio.errosDeCampo}
        erroGeral={erroSemCampos(envio.erro)}
        rotuloEnviar={papel === 'NOVATO' ? 'Enviar para revisão' : 'Salvar personagem'}
        fonteObrigatoria={papel !== 'CURADOR'}
        destinoCancelar="/personagens"
      />
    </>
  );
}

function EditarPersonagem({ id }) {
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { dados: personagem, carregando, erro, recarregar } = useRecurso(() => personagens.buscar(id), [id]);
  const { papel } = useSessao();
  const envio = useEnvio((entrada) => gravar(papel, 'EDITAR_PERSONAGEM', { alvo: id, dados: entrada }));

  async function salvar(entrada) {
    const resultado = await envio.enviar(entrada);
    if (!resultado) return;
    if (resultado.enviadaParaRevisao) {
      avisar(ENVIADO_PARA_REVISAO);
      navegar('/minhas-contribuicoes');
      return;
    }
    avisar('Personagem atualizado.');
    navegar(`/personagens/${id}`);
  }

  return (
    <>
      <Trilha itens={[
        { rotulo: 'Personagens', para: '/personagens' },
        { rotulo: personagem?.nome ?? 'Personagem', para: `/personagens/${id}` },
        { rotulo: 'Editar' }
      ]} />

      {carregando && !personagem && <Carregando texto="Carregando personagem…" />}
      <FalhaDaConsulta erro={erro} textoNaoEncontrado="Personagem não encontrado." voltarPara="/personagens"
                       aoTentarDeNovo={recarregar} />

      {personagem && (
        <>
          <div className="barra"><h2>Editar {personagem.nome}</h2></div>
          <FormularioPersonagem
            inicial={valoresDoPersonagem(personagem)}
            aoEnviar={salvar}
            enviando={envio.enviando}
            errosDoServidor={envio.errosDeCampo}
            erroGeral={erroSemCampos(envio.erro)}
            rotuloEnviar={papel === 'NOVATO' ? 'Enviar para revisão' : 'Salvar alterações'}
            fonteObrigatoria={papel !== 'CURADOR'}
            destinoCancelar={`/personagens/${id}`}
          />
        </>
      )}
    </>
  );
}