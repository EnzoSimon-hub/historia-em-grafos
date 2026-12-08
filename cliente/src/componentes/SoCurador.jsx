import { useEffect, useRef } from 'react';
import { useSessao } from '../contexto/Sessao';
import { ListaVazia } from './ListaVazia';

const MOTIVO = 'Esta tela é do curador. Entre para continuar.';

/*
 * Porteiro das telas de curador (criar, editar, nova relação).
 * Sem login, mostra o convite e abre a janela de login. Depois que o
 * formulário apareceu uma vez, continua na tela mesmo se a sessão acabar no
 * meio do caminho: assim o curador entra de novo sem perder o que digitou.
 * A proteção de verdade é da API, que recusa a escrita sem token.
 */
export function SoCurador({ children }) {
  const { curador, abrirJanela } = useSessao();
  const jaLiberado = useRef(false);
  if (curador) jaLiberado.current = true;
  const liberado = jaLiberado.current;

  useEffect(() => {
    if (!liberado) abrirJanela(MOTIVO);
  }, [liberado, abrirJanela]);

  if (liberado) return children;
  return (
    <ListaVazia texto={MOTIVO}>
      <button type="button" onClick={() => abrirJanela(MOTIVO)}>Entrar</button>
    </ListaVazia>
  );
}
