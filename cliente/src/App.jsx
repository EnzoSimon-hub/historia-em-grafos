import { BrowserRouter } from 'react-router';
import { AvisosProvedor } from './contexto/Avisos';
import { SessaoProvedor } from './contexto/Sessao';
import { Rotas } from './rotas';

/* Raiz da aplicação: o roteador (a URL decide a tela) e o estado compartilhado
   de avisos e da sessão do curador (a sessão usa os avisos, por isso fica dentro). */
export function App() {
  return (
    <BrowserRouter>
      <AvisosProvedor>
        <SessaoProvedor>
          <Rotas />
        </SessaoProvedor>
      </AvisosProvedor>
    </BrowserRouter>
  );
}
