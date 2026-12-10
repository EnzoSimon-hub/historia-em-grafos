import { Link } from 'react-router';
import { Campo } from './Campo';
import { ResumoErros } from './ResumoErros';
import { useFormulario } from '../hooks/useFormulario';
import { comFonte, paraEntradaEvento, validarEvento } from '../validacao/regras';
import { CampoFonte } from './CampoFonte';

const VAZIO = { nome: '', data: '', descricao: '', fonte: '' };
const ORDEM = ['nome', 'data', 'descricao', 'fonte'];
const MAXIMO_DESCRICAO = 500;

export function FormularioEvento({
  inicial = VAZIO, aoEnviar, enviando = false, errosDoServidor = {}, erroGeral = null,
  rotuloEnviar, destinoCancelar, fonteObrigatoria = false
}) {
  const { valores, alterar, erroDe, aoEnviar: validarEEnviar, temErroDeCampo } =
    useFormulario(inicial, comFonte(validarEvento, fonteObrigatoria), ORDEM, 'evento', errosDoServidor);

  return (
    <form onSubmit={validarEEnviar((validos) => aoEnviar(paraEntradaEvento(validos)))} noValidate>
      <ResumoErros temErroDeCampo={temErroDeCampo} erroGeral={erroGeral} />

      <fieldset>
        <legend>Evento</legend>
        <Campo id="evento-nome" rotulo="Nome" obrigatorio erro={erroDe('nome')}>
          <input type="text" maxLength={120} placeholder="Ex.: Batalha de Bosworth"
                 value={valores.nome} onChange={alterar('nome')} />
        </Campo>
        <Campo id="evento-data" rotulo="Data" erro={erroDe('data')}
               ajuda="Texto livre: dia, mês, ano ou período. Ex.: 22 de agosto de 1485">
          <input type="text" maxLength={40} value={valores.data} onChange={alterar('data')} />
        </Campo>
        <Campo id="evento-descricao" rotulo="Descrição" erro={erroDe('descricao')}
               ajuda={<>O que aconteceu e por que importa.{' '}
                 <span className="contador" aria-live="polite">{valores.descricao.length} / {MAXIMO_DESCRICAO}</span></>}>
          <textarea rows={4} maxLength={MAXIMO_DESCRICAO} value={valores.descricao} onChange={alterar('descricao')} />
        </Campo>
      </fieldset>

      <CampoFonte prefixo="evento" valor={valores.fonte} aoAlterar={alterar('fonte')} erro={erroDe('fonte')}
                  obrigatoria={fonteObrigatoria} />

      <div className="acoes">
        <button type="submit" className="botao-principal" disabled={enviando}>
          {enviando ? 'Salvando…' : rotuloEnviar}
        </button>
        <Link className="botao" to={destinoCancelar}>Cancelar</Link>
      </div>
    </form>
  );
}