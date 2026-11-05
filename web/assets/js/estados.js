/* ==========================================================================
   História em Grafos — estados.js (Etapa 05)
   --------------------------------------------------------------------------
   Módulo de interface: mostra ao usuário em que pé está uma comunicação com
   o servidor. Toda página usa as mesmas funções, então carregamento, sucesso
   e erro têm a mesma aparência em todas as telas.

   Cada função recebe a área da página (um elemento .status) onde escrever.
   ========================================================================== */

function preencher(area, tipo, ...conteudo) {
  area.className = 'status status-' + tipo;
  area.replaceChildren(...conteudo);
  area.hidden = false;
  /* O usuário pode ter clicado lá embaixo na página, longe da mensagem. */
  area.scrollIntoView({ block: 'nearest' });
}

export function mostrarCarregando(area, mensagem) {
  const indicador = document.createElement('span');
  indicador.className = 'indicador-carga';
  indicador.setAttribute('aria-hidden', 'true');
  preencher(area, 'carregando', indicador, mensagem);
}

export function mostrarSucesso(area, mensagem) {
  preencher(area, 'sucesso', mensagem);
}

export function mostrarAviso(area, mensagem) {
  preencher(area, 'aviso', mensagem);
}

/* Se a função aoTentarDeNovo for informada, a mensagem ganha o botão
   "Tentar novamente", que repete a operação que falhou. */
export function mostrarErro(area, mensagem, aoTentarDeNovo) {
  if (!aoTentarDeNovo) {
    preencher(area, 'erro', mensagem);
    return;
  }
  const botao = document.createElement('button');
  botao.type = 'button';
  botao.textContent = 'Tentar novamente';
  botao.addEventListener('click', aoTentarDeNovo);
  preencher(area, 'erro', mensagem + ' ', botao);
}

export function esconder(area) {
  area.hidden = true;
  area.replaceChildren();
}

/* Desativa um botão durante o envio, para evitar envio duplicado por duplo
   clique. Devolve a função que o libera e restaura o texto original. */
export function ocuparBotao(botao, textoTemporario) {
  const textoOriginal = botao.textContent;
  botao.disabled = true;
  botao.textContent = textoTemporario;
  return function liberar() {
    botao.disabled = false;
    botao.textContent = textoOriginal;
  };
}

/* O caminho completo de uma consulta: carregando → dados ou erro. Em caso de
   erro, "Tentar novamente" chama esta mesma função de novo. */
export async function consultar(area, buscar, aoReceber) {
  mostrarCarregando(area, 'Carregando o acervo do servidor…');

  let dados;
  try {
    dados = await buscar();
  } catch (erro) {
    mostrarErro(area, erro.message, () => consultar(area, buscar, aoReceber));
    return;
  }

  esconder(area);
  aoReceber(dados);
}
