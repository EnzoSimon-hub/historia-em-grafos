import { Link, NavLink, Outlet } from 'react-router';
import { ListaAvisos, useAvisos } from '../contexto/Avisos';
import { ROTULO_DO_PAPEL, useSessao } from '../contexto/Sessao';
import { JanelaLogin } from './JanelaLogin';

const MENU = [
  { para: '/', rotulo: 'Início' },
  { para: '/grafo', rotulo: 'Grafo' },
  { para: '/personagens', rotulo: 'Personagens' },
  { para: '/eventos', rotulo: 'Eventos' },
  { para: '/locais', rotulo: 'Locais' },
  { para: '/painel', rotulo: 'Painel' }
];

/* Moldura comum a todas as telas: o mesmo cabeçalho e rodapé do site das
   Etapas 02–05, com a sessão do curador à direita do menu. Cada rota é
   desenhada no lugar do <Outlet/>. */
export function Layout() {
  return (
    <>
      <header>
        <div>
          <h1>História em Grafos</h1>
          <p>Acervo histórico navegável por relações</p>
        </div>
        <nav aria-label="Navegação principal">
          <ul>
            {MENU.map(({ para, rotulo }) => (
              <li key={para}><NavLink to={para} end={para === '/'}>{rotulo}</NavLink></li>
            ))}
          </ul>
        </nav>
        <AreaDaSessao />
      </header>

      <ListaAvisos />
      <JanelaLogin />

      <main>
        <Outlet />
      </main>

      <footer>
        <div>
          <p>História em Grafos — interface em React (Etapa 08)</p>
          <p>Enzo Simon · Tecnologia de Construção de Software 1</p>
        </div>
      </footer>
    </>
  );
}

function AreaDaSessao() {
  const { usuario, nome, papel, sair, abrirJanela } = useSessao();
  const { avisar } = useAvisos();

  if (!usuario) {
    return (
      <div className="sessao">
        <button type="button" onClick={() => abrirJanela()}>Entrar</button>
        <Link to="/cadastro">Criar conta</Link>
      </div>
    );
  }
  return (
    <div className="sessao">
      <span>{nome} ({ROTULO_DO_PAPEL[papel]})</span>
      <Link to="/minhas-contribuicoes">Minhas contribuições</Link>
      <button type="button" onClick={() => { sair(); avisar('Sessão encerrada.'); }}>Sair</button>
    </div>
  );
}
