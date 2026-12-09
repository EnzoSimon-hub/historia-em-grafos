import { useEffect, useRef } from 'react';
import { useSessao } from '../contexto/Sessao';
import { ListaVazia } from './ListaVazia';

export const MOTIVO_CONTA = 'Esta tela é para quem tem conta. Entre para continuar.';
export const MOTIVO_CURADOR = 'Esta tela é do curador. Entre para continuar.';
const SO_DO_CURADOR = 'Esta tela é só do curador.';

/*
 * Porteiros das telas que pedem login.
 *
 * - SoLogado: criar, editar e nova relação. Qualquer conta entra: confiável e
 *   curador publicam direto, novato envia para revisão.
 * - SoCurador: telas que só o curador usa (fila e pessoas, no Painel).
 *
 * Sem login, mostram o convite e abrem a janela de login. Depois que a tela
 * apareceu uma vez, continua mesmo se a sessão acabar no meio do caminho:
 * assim a pessoa entra de novo sem perder o que digitou. A proteção de
 * verdade é da API, que recusa a escrita sem permissão.
 */
export function SoLogado({ children }) {
  const { usuario } = useSessao();
  return <Porteiro liberadoAgora={Boolean(usuario)} motivo={MOTIVO_CONTA}>{children}</Porteiro>;
}

export function SoCurador({ children }) {
  const { usuario, ehCurador } = useSessao();
  if (usuario && !ehCurador) return <ListaVazia texto={SO_DO_CURADOR} />;
  return <Porteiro liberadoAgora={ehCurador} motivo={MOTIVO_CURADOR}>{children}</Porteiro>;
}

function Porteiro({ liberadoAgora, motivo, children }) {
  const { abrirJanela } = useSessao();
  const jaLiberado = useRef(false);
  if (liberadoAgora) jaLiberado.current = true;
  const liberado = jaLiberado.current;

  useEffect(() => {
    if (!liberado) abrirJanela(motivo);
  }, [liberado, abrirJanela, motivo]);

  if (liberado) return children;
  return (
    <ListaVazia texto={motivo}>
      <button type="button" onClick={() => abrirJanela(motivo)}>Entrar</button>
    </ListaVazia>
  );
}
