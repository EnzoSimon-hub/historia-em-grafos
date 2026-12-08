import { useCallback, useRef, useState } from 'react';

/*
 * Estado de uma operação que altera dados (salvar, excluir, vincular).
 *
 *   const { enviar, enviando, erro, errosDeCampo } = useEnvio(personagens.criar);
 *   const criado = await enviar(entrada);   // undefined se falhou
 *
 * - Enquanto uma chamada está em andamento, outra é ignorada (duplo clique).
 * - A falha não é lançada: fica em `erro`, e os erros de validação (400)
 *   ficam em `errosDeCampo`, prontos para aparecer embaixo de cada campo.
 * - `limpar()` apaga o erro anterior (ao reabrir um diálogo, por exemplo).
 */
export function useEnvio(acao) {
  const [estado, setEstado] = useState({ enviando: false, erro: null, errosDeCampo: {} });
  const emAndamento = useRef(false);

  const enviar = useCallback(async (...argumentos) => {
    if (emAndamento.current) return undefined;
    emAndamento.current = true;
    setEstado((atual) => ({ ...atual, enviando: true }));
    try {
      const resultado = await acao(...argumentos);
      setEstado({ enviando: false, erro: null, errosDeCampo: {} });
      return resultado;
    } catch (erro) {
      setEstado({ enviando: false, erro, errosDeCampo: erro?.campos ?? {} });
      return undefined;
    } finally {
      emAndamento.current = false;
    }
  }, [acao]);

  const limpar = useCallback(() => setEstado((atual) => ({ ...atual, erro: null, errosDeCampo: {} })), []);

  return { ...estado, enviar, limpar };
}