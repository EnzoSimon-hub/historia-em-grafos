import { Link } from 'react-router';
import { Campo } from './Campo';
import { ResumoErros } from './ResumoErros';
import { useFormulario } from '../hooks/useFormulario';
import { paraEntradaLocal, validarLocal } from '../validacao/regras';

const VAZIO = { nome: '', tipo: '', descricao: '' };
const ORDEM = ['nome', 'tipo', 'descricao'];
const MAXIMO_DESCRICAO = 500;

export function FormularioLocal({
  inicial = VAZIO, aoEnviar, enviando = false, errosDoServidor = {}, erroGeral = null,
  rotuloEnviar, destinoCancelar
}) {
  const { valores, alterar, erroDe, aoEnviar: validarEEnviar, temErroDeCampo } =
    useFormulario(inicial, validarLocal, ORDEM, 'local', errosDoServidor);

  return (
    <form onSubmit={validarEEnviar((validos) => aoEnviar(paraEntradaLocal(validos)))} noValidate>
      <ResumoErros temErroDeCampo={temErroDeCampo} erroGeral={erroGeral} />

      <fieldset>
        <legend>Local</legend>
        <Campo id="local-nome" rotulo="Nome" obrigatorio erro={erroDe('nome')}>
          <input type="text" maxLength={120} placeholder="Ex.: York"
                 value={valores.nome} onChange={alterar('nome')} />
        </Campo>
        <Campo id="local-tipo" rotulo="Tipo" erro={erroDe('tipo')} ajuda="Reino, cidade, região… Ex.: Cidade">
          <input type="text" maxLength={40} value={valores.tipo} onChange={alterar('tipo')} />
        </Campo>
        <Campo id="local-descricao" rotulo="Descrição" erro={erroDe('descricao')}
               ajuda={<>O que o lugar foi e por que importa.{' '}
                 <span className="contador" aria-live="polite">{valores.descricao.length} / {MAXIMO_DESCRICAO}</span></>}>
          <textarea rows={4} maxLength={MAXIMO_DESCRICAO} value={valores.descricao} onChange={alterar('descricao')} />
        </Campo>
      </fieldset>

      <div className="acoes">
        <button type="submit" className="botao-principal" disabled={enviando}>
          {enviando ? 'Salvando…' : rotuloEnviar}
        </button>
        <Link className="botao" to={destinoCancelar}>Cancelar</Link>
      </div>
    </form>
  );
}