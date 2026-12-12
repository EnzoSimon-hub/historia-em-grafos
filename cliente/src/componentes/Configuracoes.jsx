import { useState } from 'react';
import { useSearchParams } from 'react-router';
import * as configuracoes from '../api/configuracoes';
import { useRecurso } from '../hooks/useRecurso';
import { useEnvio } from '../hooks/useEnvio';
import { useAvisos } from '../contexto/Avisos';
import { Campo } from './Campo';
import { Carregando } from './Carregando';
import { MensagemErro } from './MensagemErro';
import { ReiniciarApresentacao } from './ReiniciarApresentacao';

/** "0,0007": o custo vem em dólares, com a vírgula brasileira. */
const dolares = (valor) => valor.toLocaleString('pt-BR', { maximumFractionDigits: 4 });

/*
 * Configurações gerais do painel. A primeira seção controla a IA auditora:
 * ligar ou desligar a auditoria automática, escolher o modelo e pôr um teto
 * diário. Vale na hora, sem reiniciar a API. A chave da IA não passa por aqui:
 * ela fica no ambiente do servidor, e o painel só testa se ela funciona.
 */
export function Configuracoes() {
  const { dados, carregando, erro, recarregar } = useRecurso(() => configuracoes.ler(), []);
  const [parametros] = useSearchParams();

  return (
    <section aria-labelledby="titulo-configuracoes">
      <div className="barra"><h2 id="titulo-configuracoes">Configurações</h2></div>
      {carregando && !dados && <Carregando texto="Carregando configurações…" />}
      {erro && <MensagemErro erro={erro} aoTentarDeNovo={recarregar} />}
      {dados && <IaAuditora key={dados.alteradoEm ?? 'inicial'} atual={dados} aoSalvar={recarregar} />}
      {parametros.has('ensaio') && <ReiniciarApresentacao aoReiniciar={recarregar} />}
    </section>
  );
}

function IaAuditora({ atual, aoSalvar }) {
  const { avisar } = useAvisos();
  const [valores, setValores] = useState({
    auditoriaAutomatica: atual.auditoriaAutomatica,
    modelo: atual.modelo,
    limiteDiario: String(atual.limiteDiario)
  });
  const envio = useEnvio(configuracoes.salvar);
  const teste = useEnvio(configuracoes.testarCredencial);
  const [credencial, setCredencial] = useState(null);

  async function salvar(evento) {
    evento.preventDefault();
    const limite = valores.limiteDiario.trim() === '' ? null : Number(valores.limiteDiario);
    if (await envio.enviar({ ...valores, limiteDiario: limite })) {
      avisar('Configurações salvas.');
      aoSalvar();
    }
  }

  async function testar() {
    const resultado = await teste.enviar();
    if (resultado) setCredencial(resultado);
  }

  return (
    <form onSubmit={salvar} noValidate>
      <h3>IA auditora</h3>
      <p>
        A IA confere cada proposta de novato no Wikidata. Desligada, ela só roda quando você clica em
        “Auditar de novo” na fila.
      </p>

      <div className="campo">
        <label className="opcao">
          <input type="checkbox" checked={valores.auditoriaAutomatica}
                 onChange={(e) => setValores({ ...valores, auditoriaAutomatica: e.target.checked })} />
          Auditoria automática
        </label>
        {envio.errosDeCampo.auditoriaAutomatica && <small className="erro">{envio.errosDeCampo.auditoriaAutomatica}</small>}
      </div>

      <fieldset>
        <legend>Modelo</legend>
        {atual.modelos.map((m) => (
          <label key={m.id} className="opcao">
            <input type="radio" name="modelo" value={m.id} checked={valores.modelo === m.id}
                   onChange={() => setValores({ ...valores, modelo: m.id })} />
            {`${m.nome} — ~US$ ${dolares(m.custoEstimadoUsd)} por auditoria (estimativa)`}
          </label>
        ))}
        {envio.errosDeCampo.modelo && <small className="erro">{envio.errosDeCampo.modelo}</small>}
      </fieldset>

      <Campo id="limite-diario" rotulo="Limite diário de auditorias automáticas"
             ajuda={`Hoje: ${atual.usadasHoje} de ${atual.limiteDiario}`} erro={envio.errosDeCampo.limiteDiario}>
        <input type="number" min="1" max="10000" value={valores.limiteDiario}
               onChange={(e) => setValores({ ...valores, limiteDiario: e.target.value })} />
      </Campo>

      {envio.erro && Object.keys(envio.errosDeCampo).length === 0 && <MensagemErro erro={envio.erro} />}

      <p className="ajuda">
        {atual.alteradoPor
          ? `Alterado por ${atual.alteradoPor} em ${new Date(atual.alteradoEm).toLocaleString('pt-BR')}`
          : 'Ainda não alterado.'}
      </p>

      <div className="acoes">
        <button type="submit" className="botao" disabled={envio.enviando}>Salvar</button>
        <button type="button" onClick={testar} disabled={teste.enviando}>Testar credencial</button>
      </div>

      {credencial && (
        <div className={`status ${credencial.estado === 'FUNCIONANDO' ? 'status-sucesso' : 'status-aviso'}`}
             role="status" aria-label="Resultado do teste da credencial">
          {credencial.mensagem}
        </div>
      )}
      {teste.erro && <MensagemErro erro={teste.erro} />}
    </form>
  );
}
