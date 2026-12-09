import { StrictMode } from 'react';
import { render } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { AvisosProvedor } from '../contexto/Avisos';
import { CHAVE_DA_SESSAO, SessaoProvedor } from '../contexto/Sessao';
import { Rotas } from '../rotas';
import { SESSAO_DE_TESTE, sessaoCom } from './acervo';

/**
 * Renderiza a aplicação inteira já na rota pedida, como se o usuário tivesse digitado o endereço.
 * Com { curador: true }, a página abre com a sessão de curador já guardada no navegador;
 * com { papel: 'NOVATO' | 'CONFIAVEL' }, com a sessão de Ana Lima nesse papel.
 */
export function renderizarEm(caminho, { curador = false, papel = null, estrito = false } = {}) {
  if (curador) localStorage.setItem(CHAVE_DA_SESSAO, JSON.stringify(SESSAO_DE_TESTE));
  else if (papel) localStorage.setItem(CHAVE_DA_SESSAO, JSON.stringify(sessaoCom(papel)));
  const usuario = userEvent.setup();
  const arvore = (
    <MemoryRouter initialEntries={[caminho]}>
      <AvisosProvedor>
        <SessaoProvedor>
          <Rotas />
        </SessaoProvedor>
      </AvisosProvedor>
    </MemoryRouter>
  );
  /* { estrito: true } monta dentro do StrictMode, como o main.jsx no modo dev. */
  const resultado = render(estrito ? <StrictMode>{arvore}</StrictMode> : arvore);
  return { usuario, ...resultado };
}
