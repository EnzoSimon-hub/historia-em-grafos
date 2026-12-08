import { createContext, useCallback, useContext, useEffect, useMemo, useReducer, useRef } from 'react';

/*
 * Estado compartilhado entre telas: os avisos de "salvo", "excluído"...
 * A tela que termina uma operação chama avisar(); quem mostra é o Layout,
 * que fica acima de todas as rotas. Sem o contexto, o aviso teria de ser
 * passado de componente em componente por props.
 */

const DURACAO_MS = 4000;
const AvisosContexto = createContext(null);
let proximoId = 1;

export function avisosReducer(estado, acao) {
  switch (acao.tipo) {
    case 'adicionar':
      return [...estado, acao.aviso];
    case 'remover':
      return estado.filter((aviso) => aviso.id !== acao.id);
    default:
      return estado;
  }
}

export function AvisosProvedor({ children }) {
  const [avisos, despachar] = useReducer(avisosReducer, []);
  const temporizadores = useRef(new Map());

  const dispensar = useCallback((id) => {
    clearTimeout(temporizadores.current.get(id));
    temporizadores.current.delete(id);
    despachar({ tipo: 'remover', id });
  }, []);

  const avisar = useCallback((texto, tipo = 'sucesso') => {
    const id = proximoId++;
    despachar({ tipo: 'adicionar', aviso: { id, texto, tipo } });
    temporizadores.current.set(id, setTimeout(() => dispensar(id), DURACAO_MS));
  }, [dispensar]);

  useEffect(() => {
    const ativos = temporizadores.current;
    return () => ativos.forEach((temporizador) => clearTimeout(temporizador));
  }, []);

  const valor = useMemo(() => ({ avisos, avisar, dispensar }), [avisos, avisar, dispensar]);
  return <AvisosContexto.Provider value={valor}>{children}</AvisosContexto.Provider>;
}

export function useAvisos() {
  const contexto = useContext(AvisosContexto);
  if (!contexto) throw new Error('useAvisos precisa estar dentro de <AvisosProvedor>.');
  return contexto;
}

export function ListaAvisos() {
  const { avisos, dispensar } = useAvisos();
  return (
    <div className="avisos" role="status" aria-live="polite">
      {avisos.map((aviso) => (
        <p key={aviso.id} className={`status ${aviso.tipo === 'erro' ? 'status-erro' : 'status-sucesso'}`}>
          {aviso.texto}
          <button type="button" aria-label="Fechar aviso" onClick={() => dispensar(aviso.id)}>×</button>
        </p>
      ))}
    </div>
  );
}