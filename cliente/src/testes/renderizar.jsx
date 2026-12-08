import { render } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { AvisosProvedor } from '../contexto/Avisos';
import { CHAVE_DA_SESSAO, SessaoProvedor } from '../contexto/Sessao';
import { Rotas } from '../rotas';
import { SESSAO_DE_TESTE } from './acervo';

/**
 * Renderiza a aplicação inteira já na rota pedida, como se o usuário tivesse digitado o endereço.
 * Com { curador: true }, a página abre com a sessão de curador já guardada no navegador.
 */
export function renderizarEm(caminho, { curador = false } = {}) {
  if (curador) localStorage.setItem(CHAVE_DA_SESSAO, JSON.stringify(SESSAO_DE_TESTE));
  const usuario = userEvent.setup();
  const resultado = render(
    <MemoryRouter initialEntries={[caminho]}>
      <AvisosProvedor>
        <SessaoProvedor>
          <Rotas />
        </SessaoProvedor>
      </AvisosProvedor>
    </MemoryRouter>
  );
  return { usuario, ...resultado };
}
