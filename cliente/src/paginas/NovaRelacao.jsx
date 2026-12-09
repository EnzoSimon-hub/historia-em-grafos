import { Link, useNavigate, useSearchParams } from 'react-router';
import * as relacoes from '../api/relacoes';
import * as grafo from '../api/grafo';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { useFormulario } from '../hooks/useFormulario';
import { useAvisos } from '../contexto/Avisos';
import { especiesDeDestino, tiposPermitidos } from '../dominio/catalogo';
import { ESPECIES, rotaDa } from '../dominio/entidades';
import { comFonte, paraEntradaRelacao, validarRelacao } from '../validacao/regras';
import { ENVIADO_PARA_REVISAO, gravar } from '../api/escrita';
import { useSessao } from '../contexto/Sessao';
import { CampoFonte } from '../componentes/CampoFonte';
import { Trilha } from '../componentes/Trilha';
import { Carregando } from '../componentes/Carregando';
import { MensagemErro } from '../componentes/MensagemErro';
import { Campo } from '../componentes/Campo';
import { ResumoErros, erroSemCampos } from '../componentes/ResumoErros';

const ORDEM = ['origem', 'tipo', 'destino', 'descricao', 'fonte'];
const MAXIMO_DESCRICAO = 300;
const PLURAL = { Personagem: 'Personagens', Evento: 'Eventos', Local: 'Locais' };

/*
 * /relacoes/nova — liga duas entidades (o novato envia a ligação para revisão). As listas se estreitam em
 * cascata a partir do catálogo da API: a origem decide os tipos possíveis, e
 * o tipo decide as espécies de destino. ?origem=ID chega da ficha ("Criar relação").
 */
export function NovaRelacao() {
  const catalogo = useRecurso(() => relacoes.tipos(), []);
  const acervo = useRecurso(() => grafo.buscar(), []);
  const [parametros] = useSearchParams();

  return (
    <>
      <Trilha itens={[{ rotulo: 'Painel', para: '/painel' }, { rotulo: 'Nova relação' }]} />
      <div className="barra"><h2>Nova relação</h2></div>

      {(catalogo.carregando || acervo.carregando) && !(catalogo.dados && acervo.dados) && (
        <Carregando texto="Carregando catálogo e entidades…" />
      )}
      {catalogo.erro && <MensagemErro erro={catalogo.erro} aoTentarDeNovo={catalogo.recarregar} />}
      {acervo.erro && <MensagemErro erro={acervo.erro} aoTentarDeNovo={acervo.recarregar} />}

      {catalogo.dados && acervo.dados && (
        <FormularioRelacao tipos={catalogo.dados} entidades={acervo.dados.nos} origemInicial={parametros.get('origem')} />
      )}
    </>
  );
}

function FormularioRelacao({ tipos, entidades, origemInicial }) {
  const navegar = useNavigate();
  const { avisar } = useAvisos();
  const { papel } = useSessao();
  const envio = useEnvio((entrada) => gravar(papel, 'VINCULAR_RELACAO', { dados: entrada }));
  const porId = new Map(entidades.map((entidade) => [entidade.id, entidade]));
  const inicial = { origem: porId.has(origemInicial) ? origemInicial : '', tipo: '', destino: '', descricao: '', fonte: '' };
  const fonteObrigatoria = papel !== 'CURADOR';
  const { valores, alterar, definir, erroDe, aoEnviar, temErroDeCampo } =
    useFormulario(inicial, comFonte(validarRelacao, fonteObrigatoria), ORDEM, 'relacao', envio.errosDeCampo);

  const especieDe = (id) => porId.get(id)?.entidade;
  const destinoServe = (origem, tipo, destino) =>
    destino !== origem && especiesDeDestino(tipos, especieDe(origem), tipo).includes(especieDe(destino));

  /* Trocar a origem ou o tipo descarta o que deixou de fazer sentido. */
  function escolherOrigem(evento) {
    const origem = evento.target.value;
    const tipo = tiposPermitidos(tipos, especieDe(origem)).includes(valores.tipo) ? valores.tipo : '';
    definir({ origem, tipo, destino: destinoServe(origem, tipo, valores.destino) ? valores.destino : '' });
  }

  function escolherTipo(evento) {
    const tipo = evento.target.value;
    definir({ tipo, destino: destinoServe(valores.origem, tipo, valores.destino) ? valores.destino : '' });
  }

  async function salvar(validos) {
    const resultado = await envio.enviar(paraEntradaRelacao(validos));
    if (!resultado) return;
    if (resultado.enviadaParaRevisao) {
      avisar(ENVIADO_PARA_REVISAO);
      navegar('/minhas-contribuicoes');
      return;
    }
    avisar('Relação salva.');
    navegar(rotaDa(porId.get(validos.origem)));
  }

  const especiesDestino = especiesDeDestino(tipos, especieDe(valores.origem), valores.tipo);
  const destinos = entidades.filter((e) => especiesDestino.includes(e.entidade) && e.id !== valores.origem);

  return (
    <form onSubmit={aoEnviar(salvar)} noValidate>
      <ResumoErros temErroDeCampo={temErroDeCampo} erroGeral={erroSemCampos(envio.erro)} />

      <fieldset>
        <legend>Relação</legend>
        <Campo id="relacao-origem" rotulo="Origem" obrigatorio erro={erroDe('origem')}>
          <select value={valores.origem} onChange={escolherOrigem}>
            <option value="">— escolha a origem —</option>
            <OpcoesPorEspecie entidades={entidades} />
          </select>
        </Campo>
        <Campo id="relacao-tipo" rotulo="Tipo" obrigatorio erro={erroDe('tipo')}
               ajuda="Só aparecem os tipos que o catálogo permite para a origem escolhida.">
          <select value={valores.tipo} onChange={escolherTipo} disabled={!valores.origem}>
            <option value="">— escolha o tipo —</option>
            {tiposPermitidos(tipos, especieDe(valores.origem)).map((tipo) => <option key={tipo} value={tipo}>{tipo}</option>)}
          </select>
        </Campo>
        <Campo id="relacao-destino" rotulo="Destino" obrigatorio erro={erroDe('destino')}>
          <select value={valores.destino} onChange={alterar('destino')} disabled={!valores.tipo}>
            <option value="">— escolha o destino —</option>
            <OpcoesPorEspecie entidades={destinos} />
          </select>
        </Campo>
        <Campo id="relacao-descricao" rotulo="Descrição" erro={erroDe('descricao')}
               ajuda={<>Opcional: o que liga as duas entidades.{' '}
                 <span className="contador" aria-live="polite">{valores.descricao.length} / {MAXIMO_DESCRICAO}</span></>}>
          <textarea rows={3} maxLength={MAXIMO_DESCRICAO} value={valores.descricao} onChange={alterar('descricao')} />
        </Campo>
      </fieldset>

      <CampoFonte prefixo="relacao" valor={valores.fonte} aoAlterar={alterar('fonte')} erro={erroDe('fonte')}
                  obrigatoria={fonteObrigatoria} />

      <div className="acoes">
        <button type="submit" className="botao-principal" disabled={envio.enviando}>
          {envio.enviando ? 'Salvando…' : papel === 'NOVATO' ? 'Enviar para revisão' : 'Salvar relação'}
        </button>
        <Link className="botao" to={valores.origem ? rotaDa(porId.get(valores.origem)) : '/painel'}>Cancelar</Link>
      </div>
    </form>
  );
}

/* <optgroup> por espécie, cada grupo em ordem alfabética. */
function OpcoesPorEspecie({ entidades }) {
  return ESPECIES.map((especie) => {
    const daEspecie = entidades.filter((e) => e.entidade === especie)
      .sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR'));
    if (daEspecie.length === 0) return null;
    return (
      <optgroup key={especie} label={PLURAL[especie]}>
        {daEspecie.map((e) => <option key={e.id} value={e.id}>{e.nome}</option>)}
      </optgroup>
    );
  });
}
