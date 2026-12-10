import { Link } from 'react-router';
import { Campo } from './Campo';
import { ResumoErros } from './ResumoErros';
import { useFormulario } from '../hooks/useFormulario';
import { comFonte, paraEntradaPersonagem, validarPersonagem } from '../validacao/regras';
import { CampoFonte } from './CampoFonte';

const VAZIO = { nome: '', dinastia: '', regiao: '', nascimento: '', morte: '', fonte: '' };
/* Ordem dos campos na tela: o foco vai para o primeiro com erro. */
const ORDEM = ['nome', 'dinastia', 'regiao', 'nascimento', 'morte', 'fonte'];
const DINASTIAS = ['Casa Tudor', 'Casa York', 'Casa Plantageneta', 'Casa Stuart'];

/*
 * Usado tanto para criar quanto para editar: quem usa decide o que fazer com
 * os dados (aoEnviar) e informa os erros que a API devolveu.
 */
export function FormularioPersonagem({
  inicial = VAZIO, aoEnviar, enviando = false, errosDoServidor = {}, erroGeral = null,
  rotuloEnviar, destinoCancelar, fonteObrigatoria = false
}) {
  const { valores, alterar, erroDe, aoEnviar: validarEEnviar, temErroDeCampo } =
    useFormulario(inicial, comFonte(validarPersonagem, fonteObrigatoria), ORDEM, 'personagem', errosDoServidor);

  return (
    <form onSubmit={validarEEnviar((validos) => aoEnviar(paraEntradaPersonagem(validos)))} noValidate>
      <ResumoErros temErroDeCampo={temErroDeCampo} erroGeral={erroGeral} />

      <fieldset>
        <legend>Identificação</legend>
        <Campo id="personagem-nome" rotulo="Nome" obrigatorio erro={erroDe('nome')}
               ajuda="Nome pelo qual o personagem é conhecido historicamente.">
          <input type="text" maxLength={120} placeholder="Ex.: Henrique VII"
                 value={valores.nome} onChange={alterar('nome')} />
        </Campo>
        <Campo id="personagem-dinastia" rotulo="Dinastia" erro={erroDe('dinastia')}>
          <input type="text" list="dinastias" maxLength={80} placeholder="Ex.: Casa Tudor"
                 value={valores.dinastia} onChange={alterar('dinastia')} />
        </Campo>
        <datalist id="dinastias">
          {DINASTIAS.map((dinastia) => <option key={dinastia} value={dinastia} />)}
        </datalist>
        <Campo id="personagem-regiao" rotulo="Região" erro={erroDe('regiao')}>
          <input type="text" maxLength={80} placeholder="Ex.: Inglaterra"
                 value={valores.regiao} onChange={alterar('regiao')} />
        </Campo>
      </fieldset>

      <fieldset>
        <legend>Período de vida</legend>
        <div className="dupla">
          <Campo id="personagem-nascimento" rotulo="Ano de nascimento" erro={erroDe('nascimento')}>
            <input type="text" placeholder="1457"
                   value={valores.nascimento} onChange={alterar('nascimento')} />
          </Campo>
          <Campo id="personagem-morte" rotulo="Ano de morte" erro={erroDe('morte')}>
            <input type="text" placeholder="1509"
                   value={valores.morte} onChange={alterar('morte')} />
          </Campo>
        </div>
        <small className="ajuda">
          Use valores negativos para datas anteriores a Cristo. Deixe em branco quando a data for desconhecida.
        </small>
      </fieldset>

      <CampoFonte prefixo="personagem" valor={valores.fonte} aoAlterar={alterar('fonte')} erro={erroDe('fonte')}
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