import { useNavigate, useParams } from 'react-router';
import * as eventos from '../api/eventos';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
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
  const envio = useEnvio(eventos.criar);

  async function salvar(entrada) {
    const criado = await envio.enviar(entrada);
    if (criado) {
      avisar('Evento criado.');
      navegar(`/eventos/${criado.id}`);
    }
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
        rotuloEnviar="Salvar evento"
        destinoCancelar="/eventos"
      />
    </>
  );
}

function EditarEvento({ id }) {
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { dados: evento, carregando, erro, recarregar } = useRecurso(() => eventos.buscar(id), [id]);
  const envio = useEnvio((entrada) => eventos.atualizar(id, entrada));

  async function salvar(entrada) {
    if (await envio.enviar(entrada)) {
      avisar('Evento atualizado.');
      navegar(`/eventos/${id}`);
    }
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
            rotuloEnviar="Salvar alterações"
            destinoCancelar={`/eventos/${id}`}
          />
        </>
      )}
    </>
  );
}