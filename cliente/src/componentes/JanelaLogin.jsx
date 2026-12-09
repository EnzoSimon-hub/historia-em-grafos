import { useEffect, useId, useRef } from 'react';
import { Link } from 'react-router';
import * as sessaoApi from '../api/sessao';
import { useSessao } from '../contexto/Sessao';
import { useAvisos } from '../contexto/Avisos';
import { useEnvio } from '../hooks/useEnvio';
import { useFormulario } from '../hooks/useFormulario';
import { validarLogin } from '../validacao/regras';
import { Campo } from './Campo';
import { MensagemErro } from './MensagemErro';

const VAZIO = { usuario: '', senha: '' };
const ORDEM = ['usuario', 'senha'];

/*
 * Janela de login, num <dialog> como a confirmação de exclusão.
 * O visitante nunca é obrigado a passar por ela (proposta 7.1): só abre pelo
 * botão "Entrar", numa tela de curador ou quando a API recusa a sessão.
 */
export function JanelaLogin() {
  const { janela, fecharJanela } = useSessao();
  if (!janela.aberta) return null;
  return <Formulario motivo={janela.motivo} aoFechar={fecharJanela} />;
}

function Formulario({ motivo, aoFechar }) {
  const dialogo = useRef(null);
  const idTitulo = useId();
  const { entrar } = useSessao();
  const { avisar } = useAvisos();
  const envio = useEnvio(sessaoApi.entrar);
  const { valores, alterar, erroDe, aoEnviar } = useFormulario(VAZIO, validarLogin, ORDEM, 'login');

  useEffect(() => {
    const elemento = dialogo.current;
    if (elemento && !elemento.open) elemento.showModal();
  }, []);

  async function enviar({ usuario, senha }) {
    const sessao = await envio.enviar(usuario.trim(), senha);
    if (sessao) {
      entrar(sessao);
      avisar(`Sessão iniciada como ${sessao.usuario}.`);
    }
  }

  return (
    <dialog
      ref={dialogo}
      className="dialogo dialogo-login"
      aria-labelledby={idTitulo}
      onCancel={(evento) => { evento.preventDefault(); if (!envio.enviando) aoFechar(); }}
    >
      <h3 id={idTitulo}>Entrar</h3>
      {motivo && <p>{motivo}</p>}
      <form onSubmit={aoEnviar(enviar)} noValidate>
        <Campo id="login-usuario" rotulo="Usuário" obrigatorio erro={erroDe('usuario')}>
          <input type="text" autoComplete="username" value={valores.usuario} onChange={alterar('usuario')} />
        </Campo>
        <Campo id="login-senha" rotulo="Senha" obrigatorio erro={erroDe('senha')}>
          <input type="password" autoComplete="current-password" value={valores.senha} onChange={alterar('senha')} />
        </Campo>
        {envio.erro && <MensagemErro erro={envio.erro} />}
        <div className="acoes">
          <button type="submit" className="botao-principal" disabled={envio.enviando}>
            {envio.enviando ? 'Entrando…' : 'Entrar'}
          </button>
          <button type="button" onClick={aoFechar} disabled={envio.enviando}>Cancelar</button>
        </div>
        <p className="convite-cadastro">
          Ainda não tem conta? <Link to="/cadastro" onClick={aoFechar}>Criar conta</Link>
        </p>
      </form>
    </dialog>
  );
}
