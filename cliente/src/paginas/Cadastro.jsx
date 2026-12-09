import { useState } from 'react';
import { useNavigate } from 'react-router';
import * as sessaoApi from '../api/sessao';
import * as usuariosApi from '../api/usuarios';
import { Campo } from '../componentes/Campo';
import { MensagemErro } from '../componentes/MensagemErro';
import { useAvisos } from '../contexto/Avisos';
import { useSessao } from '../contexto/Sessao';
import { useFormulario } from '../hooks/useFormulario';
import { validarCadastro } from '../validacao/regras';

const VAZIO = { login: '', nome: '', senha: '' };
const ORDEM = ['login', 'nome', 'senha'];

/*
 * Criar conta. Toda conta nova começa como novata: propõe mudanças, e o
 * curador revisa. Depois de criar, já entra com a conta nova.
 */
export function Cadastro() {
  const { entrar } = useSessao();
  const { avisar } = useAvisos();
  const navegar = useNavigate();
  const [enviando, setEnviando] = useState(false);
  const [erro, setErro] = useState(null);
  const [errosDoServidor, setErrosDoServidor] = useState({});
  const { valores, alterar, erroDe, aoEnviar } = useFormulario(VAZIO, validarCadastro, ORDEM, 'cadastro',
    errosDoServidor);

  async function enviar({ login, nome, senha }) {
    if (enviando) return;
    setEnviando(true);
    setErro(null);
    setErrosDoServidor({});
    try {
      await usuariosApi.cadastrar({ login: login.trim(), nome: nome.trim(), senha });
      const sessao = await sessaoApi.entrar(login.trim().toLowerCase(), senha);
      entrar(sessao);
      avisar(`Conta criada. Bem-vindo(a), ${sessao.nome ?? sessao.usuario}!`);
      navegar('/');
    } catch (falha) {
      /* 409: o detalhe da API ("Esse login já existe…") vai para junto do campo. */
      if (falha?.status === 409) setErrosDoServidor({ login: falha.mensagem });
      else if (falha?.status === 400) setErrosDoServidor(falha.campos ?? {});
      else setErro(falha);
      setEnviando(false);
    }
  }

  return (
    <section className="formulario-pagina">
      <h2>Criar conta</h2>
      <p>
        Contas novas enviam mudanças para revisão do curador. Com o tempo, quem contribui bem
        passa a publicar direto.
      </p>
      <form onSubmit={aoEnviar(enviar)} noValidate>
        <Campo id="cadastro-login" rotulo="Login" obrigatorio erro={erroDe('login')}
          ajuda="De 3 a 30 letras minúsculas, números, ponto ou sublinhado.">
          <input type="text" autoComplete="username" value={valores.login} onChange={alterar('login')} />
        </Campo>
        <Campo id="cadastro-nome" rotulo="Nome" obrigatorio erro={erroDe('nome')}>
          <input type="text" autoComplete="name" value={valores.nome} onChange={alterar('nome')} />
        </Campo>
        <Campo id="cadastro-senha" rotulo="Senha" obrigatorio erro={erroDe('senha')} ajuda="Pelo menos 8 caracteres.">
          <input type="password" autoComplete="new-password" value={valores.senha} onChange={alterar('senha')} />
        </Campo>
        {erro && <MensagemErro erro={erro} />}
        <div className="acoes">
          <button type="submit" className="botao-principal" disabled={enviando}>
            {enviando ? 'Criando…' : 'Criar conta'}
          </button>
        </div>
      </form>
    </section>
  );
}
