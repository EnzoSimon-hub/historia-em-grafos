import { useEffect, useRef, useState } from 'react';

/*
 * Estado de uma consulta à API: os dados, se ainda está carregando e o erro.
 * Toda tela de consulta usa este hook em vez de repetir useState + useEffect.
 *
 *   const { dados, carregando, erro, recarregar } =
 *     useRecurso(() => personagens.buscar(id), [id]);
 *
 * - Quando as dependências mudam (outra ficha), os dados antigos somem e a
 *   consulta é refeita.
 * - recarregar() refaz a mesma consulta mantendo os dados na tela até a nova
 *   resposta chegar (usado depois de vincular/desvincular).
 * - Uma resposta que chega depois de a tela ter mudado é descartada.
 */
export function useRecurso(carregar, dependencias) {
  const chave = JSON.stringify(dependencias);
  /* O estado guarda de qual consulta (chave) ele é. Assim, no primeiro render
     com dependências novas, os dados antigos já não são devolvidos. */
  const [estado, setEstado] = useState({ chave, dados: null, carregando: true, erro: null });
  const [versao, setVersao] = useState(0);

  useEffect(() => {
    let vigente = true;
    setEstado((atual) => ({ chave, dados: atual.chave === chave ? atual.dados : null, carregando: true, erro: null }));

    carregar().then(
      (dados) => { if (vigente) setEstado({ chave, dados, carregando: false, erro: null }); },
      (erro) => { if (vigente) setEstado({ chave, dados: null, carregando: false, erro }); }
    );

    return () => { vigente = false; };
    // carregar é recriada a cada render; quem decide quando recarregar são as dependências.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [chave, versao]);

  const recarregar = useRef(() => setVersao((v) => v + 1)).current;
  const atual = estado.chave === chave ? estado : { dados: null, carregando: true, erro: null };
  return { dados: atual.dados, carregando: atual.carregando, erro: atual.erro, recarregar };
}