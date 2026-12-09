import { useState } from 'react';
import * as usuarios from '../api/usuarios';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { useAvisos } from '../contexto/Avisos';
import { ROTULO_DO_PAPEL } from '../contexto/Sessao';
import { Carregando } from './Carregando';
import { MensagemErro } from './MensagemErro';
import { ConfirmarExclusao } from './ConfirmarExclusao';

/*
 * Pessoas: o curador decide em quem confiar olhando o histórico de cada um.
 * Rebaixar vale na hora (a API confere o papel a cada requisição). "Desfazer
 * tudo" volta o que a pessoa publicou, sem tocar no que outros mudaram depois.
 */
export function Pessoas() {
  const { avisar } = useAvisos();
  const { dados, carregando, erro, recarregar } = useRecurso(() => usuarios.listar(), []);
  const [desfazendo, setDesfazendo] = useState(null);
  const [relatorio, setRelatorio] = useState(null);
  const acao = useEnvio(async (fazer) => fazer());

  async function mudarPapel(pessoa, papel) {
    if (await acao.enviar(() => usuarios.mudarPapel(pessoa.login, papel))) {
      avisar(papel === 'CONFIAVEL' ? `${pessoa.nome} agora é confiável.` : `${pessoa.nome} voltou a ser novato.`);
      recarregar();
    }
  }

  async function rebaixarEDesfazer() {
    const pessoa = desfazendo;
    const resultado = await acao.enviar(async () => {
      if (pessoa.papel !== 'NOVATO') await usuarios.mudarPapel(pessoa.login, 'NOVATO');
      return usuarios.desfazer(pessoa.login);
    });
    if (resultado) {
      setRelatorio({ nome: pessoa.nome, ...resultado });
      setDesfazendo(null);
      recarregar();
    }
  }

  return (
    <section aria-labelledby="titulo-pessoas">
      <div className="barra"><h2 id="titulo-pessoas">Pessoas</h2></div>
      <p>Contas novas começam como novatas. Promova quem tem um bom histórico de contribuições aprovadas.</p>

      {relatorio && (
        <div className="status status-sucesso" role="status">
          <strong>{relatorio.desfeitos === 1 ? '1 mudança desfeita' : `${relatorio.desfeitos} mudanças desfeitas`}</strong>
          {' '}({relatorio.nome}).
          {relatorio.conflitos.length > 0 && (
            <>
              <p>Não desfeitas — alguém alterou depois; revise à mão:</p>
              <ul>
                {relatorio.conflitos.map((c) => <li key={c.registro}>{`${c.alvo} — ${c.motivo}`}</li>)}
              </ul>
            </>
          )}
        </div>
      )}

      {carregando && !dados && <Carregando texto="Carregando pessoas…" />}
      {erro && <MensagemErro erro={erro} aoTentarDeNovo={recarregar} />}
      {acao.erro && !desfazendo && <MensagemErro erro={acao.erro} />}

      {dados && (
        <div className="rolagem">
          <table aria-labelledby="titulo-pessoas">
            <thead>
              <tr>
                <th scope="col">Login</th>
                <th scope="col">Nome</th>
                <th scope="col">Papel</th>
                <th scope="col">Aprovadas</th>
                <th scope="col">Recusadas</th>
                <th scope="col">Pendentes</th>
                <th scope="col">Ações</th>
              </tr>
            </thead>
            <tbody>
              {dados.map((p) => (
                <tr key={p.login}>
                  <td><small>{p.login}</small></td>
                  <td>{p.nome}</td>
                  <td>{ROTULO_DO_PAPEL[p.papel] ?? p.papel}</td>
                  <td>{p.aprovadas}</td>
                  <td>{p.recusadas}</td>
                  <td>{p.pendentes}</td>
                  <td>
                    {p.papel === 'NOVATO' && (
                      <button type="button" onClick={() => mudarPapel(p, 'CONFIAVEL')} disabled={acao.enviando}>Tornar confiável</button>
                    )}
                    {p.papel === 'CONFIAVEL' && (
                      <button type="button" onClick={() => mudarPapel(p, 'NOVATO')} disabled={acao.enviando}>Rebaixar</button>
                    )}
                    {p.papel !== 'CURADOR' && (
                      <button type="button" className="botao-perigo" disabled={acao.enviando}
                              onClick={() => { acao.limpar(); setDesfazendo(p); }}>
                        {p.papel === 'CONFIAVEL' ? 'Rebaixar e desfazer tudo' : 'Desfazer tudo'}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <ConfirmarExclusao
        aberto={Boolean(desfazendo)}
        titulo={desfazendo?.papel === 'CONFIAVEL' ? 'Rebaixar e desfazer tudo' : 'Desfazer tudo'}
        texto={desfazendo ? `Isso tira a confiança de ${desfazendo.nome} e desfaz tudo o que essa pessoa publicou. Continuar?` : ''}
        aoConfirmar={rebaixarEDesfazer}
        aoCancelar={() => setDesfazendo(null)}
        enviando={acao.enviando}
        erro={desfazendo ? acao.erro : null}
        rotuloConfirmar={desfazendo?.papel === 'CONFIAVEL' ? 'Rebaixar e desfazer' : 'Desfazer'}
        rotuloEnviando="Desfazendo…"
      />
    </section>
  );
}
