import { useState } from 'react';

/*
 * Estado de um formulário controlado: os valores digitados e os erros da
 * validação no navegador. Os erros que a API devolveu (errosDoServidor)
 * aparecem nos mesmos campos.
 *
 *   const formulario = useFormulario(inicial, validarEvento, ORDEM, 'evento', errosDoServidor);
 *   <input value={formulario.valores.nome} onChange={formulario.alterar('nome')} />
 *   <form onSubmit={formulario.aoEnviar((valores) => ...)}>
 */
export function useFormulario(inicial, validar, ordem, prefixoId, errosDoServidor = {}) {
  const [valores, setValores] = useState(inicial);
  const [erros, setErros] = useState({});

  const alterar = (campo) => (evento) => setValores((atuais) => ({ ...atuais, [campo]: evento.target.value }));
  /** Troca vários valores de uma vez (ex.: escolher outra origem limpa tipo e destino). */
  const definir = (parcial) => setValores((atuais) => ({ ...atuais, ...parcial }));
  const erroDe = (campo) => erros[campo] ?? errosDoServidor[campo];

  /** Valida; com erro, foca o primeiro campo inválido; sem erro, chama `quandoValido(valores)`. */
  const aoEnviar = (quandoValido) => (evento) => {
    evento.preventDefault();
    const encontrados = validar(valores);
    setErros(encontrados);
    const primeiro = ordem.find((campo) => encontrados[campo]);
    if (primeiro) {
      document.getElementById(`${prefixoId}-${primeiro}`)?.focus();
      return;
    }
    quandoValido(valores);
  };

  const limpar = () => {
    setValores(inicial);
    setErros({});
  };

  return { valores, alterar, definir, erroDe, aoEnviar, limpar, temErroDeCampo: ordem.some((campo) => erroDe(campo)) };
}