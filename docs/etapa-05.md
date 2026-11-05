# ETAPA 05 — Modularização e Comunicação Assíncrona

**Aplicação:** História em Grafos
**Aluno:** Enzo Simon
**Disciplina:** Tecnologia de Construção de Software 1
**Professor:** Jaderson
**Data:** 05/11/2026

---

## Sumário da entrega

| Exigência do enunciado | Onde é atendida |
|---|---|
| Separar o código em módulos | item 2 — módulos ES com `import` / `export` |
| Evitar um único arquivo contendo toda a lógica | item 2 — comunicação, regras, estados e cada tela em arquivos próprios |
| Implementar chamadas assíncronas | item 3 — `web/assets/js/api.js` |
| Utilizar Fetch API, Axios ou mecanismo equivalente | item 3 — **Fetch API** |
| Trabalhar com Promises e/ou async/await | item 3 — `async/await` e `Promise.all` |
| Tratar estados de carregamento | item 4.3 |
| Tratar erros de comunicação | item 4.5 |
| Utilizar dados externos ou um serviço simulado | item 1 — **json-server** (mock server) |
| Demonstrar uma operação de consulta | item 4.1 |
| Demonstrar uma operação submetida ao servidor ou serviço simulado | item 4.2 |
| Demonstrar tratamento de sucesso | item 4.4 |
| Demonstrar tratamento de erro | item 4.5 |
| Demonstrar tratamento de carregamento | item 4.3 |

O enunciado desta etapa não define o nome da tag nem um arquivo de documentação. Foi mantido o
padrão das etapas anteriores: tag **`etapa-05`**, documento **`/docs/etapa-05.md`** e evidências
em **`/docs/evidencias/etapa-05/`**.

Até a Etapa 04 os dados ficavam no `localStorage` do navegador. Nesta etapa eles passam a estar
em um **servidor**: as telas consultam o acervo pela rede, enviam alterações e mostram ao usuário
o que está acontecendo em cada momento — carregando, deu certo ou deu errado.

---

## 1. Serviço simulado

O enunciado permite "uma API pública, um mock server ou outra fonte de dados". Foi escolhido o
**json-server 0.17.4**, que transforma um arquivo JSON em uma API REST, sem código de servidor:

| Arquivo | Papel |
|---|---|
| `servidor/acervo-inicial.json` | acervo de exemplo, versionado: 6 personagens, 4 eventos, 3 locais e 19 relações |
| `servidor/db.json` | cópia de trabalho, alterada pelo servidor a cada `POST` e `DELETE` (fora do Git) |
| `package.json` | os comandos `npm start` e `npm run restaurar` |

| Método e endereço | Uso na aplicação |
|---|---|
| `GET /personagens`, `/eventos`, `/locais`, `/relacoes` | consulta o acervo |
| `POST /personagens` | inclui um personagem |
| `DELETE /personagens/:id`, `/eventos/:id`, `/locais/:id` | remove uma entidade |
| `DELETE /relacoes/:id` | remove uma relação (remoção em cascata) |

**Decisões:**

- **Mock em vez do Spring Boot.** O servidor Java descrito na proposta exigiria banco de dados e
  autenticação, que não são pedidos aqui. O foco desta etapa é o front-end: como
  `web/assets/js/api.js` é o único arquivo que conhece a comunicação, trocar o mock pela API real
  mais tarde não afeta as telas.
- **Mesmo servidor para páginas e dados.** O json-server também entrega a pasta `web/`
  (`--static web`), então não há configuração de CORS. Além disso, módulos ES não carregam pelo
  protocolo `file://`, e o servidor resolve isso também.
- **Atraso de 600 ms (`--delay 600`).** Um servidor local responde rápido demais para o usuário
  perceber o carregamento. O atraso simula a rede e deixa esse estado visível.
- **Sem `--watch`.** Com essa opção, o json-server reinicia ao perceber a alteração no próprio
  `db.json`, derrubando as requisições em andamento. Isso quebrava a remoção em cascata, que faz
  várias chamadas seguidas. Consequência: para restaurar o acervo é preciso reiniciar o servidor.

---

## 2. Organização em módulos

Os scripts deixam de ser clássicos (`<script src>` com um objeto global `window.Acervo`) e passam
a ser **módulos ES**. Cada página carrega apenas o seu módulo, que importa o que precisa:

```html
<script type="module" src="assets/js/personagens.js"></script>
```

```
web/assets/js/
├── api.js                  ← comunicação: único arquivo que usa fetch
├── acervo.js               ← regras: consultas sobre os dados e utilitários de texto
├── estados.js              ← interface: carregando, sucesso e erro
├── personagens.js          ← tela de listagem
├── cadastro-personagem.js  ← tela de cadastro
├── painel.js               ← tela do painel
├── grafo.js                ← tela do grafo
└── vendor/cytoscape.min.js ← biblioteca de desenho do grafo (script clássico)
```

| Módulo | Responsabilidade | Exporta |
|---|---|---|
| `api.js` | falar com o servidor e transformar falhas em mensagens | `buscarAcervo`, `criarPersonagem`, `removerEntidade` |
| `acervo.js` | consultar os dados recebidos, sem saber de onde vieram nem mexer na tela | `todasAsEntidades`, `buscarEntidade`, `relacoesDe`, `proximoId`, `normalizar`, `slugDinastia`, `formatarPeriodo`, `plural` |
| `estados.js` | mostrar o andamento de uma comunicação, igual em todas as telas | `consultar`, `mostrarCarregando`, `mostrarSucesso`, `mostrarAviso`, `mostrarErro`, `esconder`, `ocuparBotao` |
| telas | ligar os eventos e desenhar a página | — |

O sentido das dependências é sempre o mesmo: as telas importam os três módulos de apoio, e estes
não importam as telas.

```
personagens.js  cadastro-personagem.js  painel.js  grafo.js
        │                 │                 │          │
        └────────┬────────┴────────┬────────┘          │
                 ▼                 ▼                   ▼
             api.js            acervo.js           estados.js
```

---

## 3. Comunicação assíncrona

Toda chamada passa por uma única função, `requisitar()` (`api.js:22`):

```js
async function requisitar(caminho, opcoes = {}) {
  const controle = new AbortController();
  const temporizador = setTimeout(() => controle.abort(), TEMPO_LIMITE_MS);

  try {
    const resposta = await fetch(caminho, { ...opcoes, signal: controle.signal });
    if (!resposta.ok) {
      throw new Error(`O servidor recusou a operação (erro ${resposta.status}).`, { cause: 'http' });
    }
    return await resposta.json();
  } catch (erro) {
    /* transforma cada tipo de falha em uma mensagem para o usuário */
  } finally {
    clearTimeout(temporizador);
  }
}
```

| Conceito | Onde aparece | Por quê |
|---|---|---|
| **Fetch API** | `api.js:29` | é a forma nativa do navegador de fazer requisições |
| **`async/await`** | `api.js:22`, `cadastro-personagem.js:262`, `painel.js:213`, `estados.js:67` | deixa o código assíncrono com leitura de cima para baixo |
| **`Promise.all`** | `api.js:53` e `api.js:75` | faz chamadas em paralelo e falha se qualquer uma falhar: a tela nunca desenha um acervo pela metade |
| **`try/catch/finally`** | `api.js:28-45`, `cadastro-personagem.js:267-286`, `painel.js:219-251` | `catch` trata a falha; `finally` libera o botão, com ou sem erro |
| **`resposta.ok`** | `api.js:30` | `fetch` só rejeita quando não há resposta; um erro 404 ou 500 precisa ser conferido |
| **`AbortController`** | `api.js:25` | `fetch` não tem limite de tempo próprio; a chamada é cancelada depois de 8 segundos |
| **Módulos ES** | `import` / `export` em todos os arquivos | cada arquivo declara do que depende, sem variáveis globais |

---

## 4. O que a entrega demonstra

### 4.1 Operação de consulta

Ao abrir, a listagem, o cadastro, o painel e o grafo chamam `consultar()` (`estados.js:67`), que
faz sempre o mesmo caminho:

```
mostra "Carregando…"  →  await buscarAcervo()  →  esconde o aviso e desenha a tela
                                     └─ se falhar →  mensagem de erro + "Tentar novamente"
```

O botão **Atualizar lista**, na listagem (`personagens.js:308`), repete a consulta sem recarregar
a página. Busca, filtro e ordenação da Etapa 04 continuam funcionando sobre os dados já recebidos,
sem novas chamadas.

### 4.2 Operação submetida ao servidor

- **Inclusão (`POST`)** — `salvar()` em `cadastro-personagem.js:262`. Depois de validar o
  formulário, busca a lista de novo, para enxergar um cadastro feito em outra aba, e envia o
  personagem com `criarPersonagem()`.
- **Remoção em cascata (`DELETE`)** — `remover()` em `painel.js:213`. Remove primeiro as relações
  ligadas à entidade e, depois, a própria entidade (`api.js:74`). Nessa ordem, uma falha no meio
  nunca deixa relação apontando para uma entidade inexistente.

Os dados continuam gravados depois de recarregar a página, porque ficam no `servidor/db.json`.

### 4.3 Tratamento de carregamento

| Situação | O que o usuário vê | Código |
|---|---|---|
| Consulta em andamento | indicador giratório e "Carregando o acervo do servidor…" | `consultar()`, `estados.js:67` |
| Envio do cadastro | "Enviando o personagem ao servidor…" e botão "Salvando…" desativado | `cadastro-personagem.js:264-265` |
| Remoção em andamento | "Removendo a entidade do servidor…" e botão "Removendo…" desativado | `painel.js:216-217` |

O botão desativado (`ocuparBotao`, `estados.js:55`) evita envio duplicado por duplo clique. O
indicador está em `estilo.css`, seção 13, e não gira para quem configurou o sistema para reduzir
animações (`prefers-reduced-motion`).

### 4.4 Tratamento de sucesso

| Operação | Resultado |
|---|---|
| Consulta | aviso de carregamento some e a tela é desenhada com os dados |
| Inclusão | vai para a listagem, com o cartão novo destacado e a mensagem "…foi cadastrado no servidor com o identificador PER-0007." |
| Remoção | indicadores e tabela são atualizados **só depois da confirmação do servidor**, com a mensagem "…removido(a) com 4 relações desfeitas." |

### 4.5 Tratamento de erro

| # | Situação | Mensagem exibida | O que acontece |
|---|---|---|---|
| 1 | Servidor desligado | Não foi possível falar com o servidor. Confira se ele está ligado (npm start). | botão "Tentar novamente" |
| 2 | Servidor responde com erro (404, 500…) | O servidor recusou a operação (erro 500). | botão "Tentar novamente" |
| 3 | Servidor não responde em 8 segundos | O servidor demorou demais para responder. Tente novamente. | chamada cancelada; botão "Tentar novamente" |
| 4 | Resposta que não é JSON | O servidor enviou uma resposta em formato inesperado. | botão "Tentar novamente" |
| 5 | Falha ao salvar o cadastro | O personagem não foi salvo. + motivo | **o que foi digitado continua no formulário** |
| 6 | Falha ao remover | A remoção não foi concluída. + motivo | a tela não muda |
| 7 | Falha no meio da cascata | A remoção não foi concluída. + motivo | a nova tentativa busca os dados de novo e termina o que faltou |
| 8 | Falha ao atualizar a lista | mensagem do item 1 | os cartões já exibidos continuam na tela |
| 9 | Entidade já removida em outra aba | A entidade … não existe mais no acervo. A lista foi atualizada. | a tela é atualizada |
| 10 | Nome cadastrado em outra aba enquanto o formulário estava aberto | Já existe um personagem chamado … | não envia; a lista é conferida de novo antes do `POST` |
| 11 | Página aberta com duplo clique, sem servidor | Aguardando os dados. Se esta mensagem não sumir, abra o projeto pelo servidor… | o texto já está no HTML e é trocado quando os módulos rodam; sem servidor, ele permanece |

As mensagens aparecem no topo da área de trabalho e a página rola até elas (`estados.js:16`), para
que sejam vistas mesmo quando o clique foi no fim de um formulário longo.

---

## 5. O que mudou em relação à Etapa 04

| Antes (Etapa 04) | Agora (Etapa 05) |
|---|---|
| dados no `localStorage` | dados no servidor simulado |
| abria com duplo clique | exige `npm install` e `npm start` |
| objeto global `window.Acervo` | `import` / `export` |
| `acervo.js` com dados, gravação e consultas | gravação em `api.js`, dados em JSON, consultas em `acervo.js` |
| botão "Restaurar acervo de exemplo" no painel | comando `npm run restaurar` (a restauração não é uma função do usuário da aplicação) |
| — | botão "Atualizar lista" na listagem, que permite demonstrar erro na consulta |

As validações e as regras de busca, filtro, ordenação e modal da Etapa 04 foram mantidas.

---

## 6. Matriz de evidências

| Requisito | Arquivo(s) | Evidência |
|---|---|---|
| **Separar o código em módulos** | `web/assets/js/` | `export` em `api.js`, `acervo.js`, `estados.js`; `import` em `personagens.js:18-20`, `cadastro-personagem.js:20-22`, `painel.js:19-21`, `grafo.js:20-22`; `type="module"` nos HTML |
| **Evitar arquivo único** | `web/assets/js/` | sete módulos próprios, com responsabilidades separadas — item 2 |
| **Chamadas assíncronas** | `api.js` | `requisitar()` em `api.js:22`, `buscarAcervo()` em `:52`, `criarPersonagem()` em `:64`, `removerEntidade()` em `:74` |
| **Fetch API** | `api.js` | `fetch(...)` em `api.js:29` |
| **Promises e async/await** | `api.js`, `estados.js`, telas | `Promise.all` em `api.js:53` e `:75`; `await` em `estados.js:72`, `cadastro-personagem.js:270` e `:279`, `painel.js:222` e `:235` |
| **Estados de carregamento** | `estados.js`, `estilo.css` (seção 13) | `mostrarCarregando()` em `estados.js:19`, `ocuparBotao()` em `:55`. Capturas `01`, `04`, `07` |
| **Erros de comunicação** | `api.js`, `estados.js` | classificação em `api.js:34-42`; `mostrarErro()` em `estados.js:36`. Capturas `03`, `06`, `09`, `13` |
| **Dados externos ou serviço simulado** | `servidor/`, `package.json` | json-server com `servidor/acervo-inicial.json`; script `start` em `package.json:8` |
| **Consulta** | `personagens.js`, `painel.js`, `grafo.js`, `cadastro-personagem.js` | `consultar(...)` em `personagens.js:298`, `painel.js:350`, `grafo.js:283`, `cadastro-personagem.js:347`. Capturas `01`, `02`, `12` |
| **Operação submetida** | `cadastro-personagem.js`, `painel.js` | `POST` em `cadastro-personagem.js:279`; `DELETE` em `painel.js:235`. Capturas `04`, `05`, `07`, `08` |
| **Tratamento de sucesso** | `personagens.js`, `painel.js` | `mostrarSucesso` em `personagens.js:265` e `painel.js:243`. Capturas `02`, `05`, `08`, `10` |
| **Tratamento de erro** | `cadastro-personagem.js`, `painel.js`, `estados.js` | `catch` em `cadastro-personagem.js:281`, `painel.js:246`, `estados.js:73`. Capturas `03`, `06`, `09` |
| **Tratamento de carregamento** | `estados.js`, `cadastro-personagem.js`, `painel.js` | `cadastro-personagem.js:264-265`, `painel.js:216-217`, `estados.js:68`. Capturas `01`, `04`, `07` |

---

## 7. Como executar e testar

### 7.1 Execução

É preciso ter o **Node.js** instalado.

```bash
git checkout etapa-05
npm install
npm start
```

Depois, abrir **http://localhost:3000** no navegador. Para parar o servidor, use `Ctrl+C` no
terminal.

Para voltar ao acervo de exemplo: pare o servidor, rode `npm run restaurar` e ligue de novo com
`npm start`.

### 7.2 Roteiro de teste

Comece com o acervo restaurado.

| # | Ação | Resultado esperado |
|---|---|---|
| 1 | Abrir `/personagens.html` | **carregamento:** aviso giratório por cerca de 1 segundo |
| 2 | Aguardar | **consulta com sucesso:** 6 cartões, título "6 personagens no acervo" |
| 3 | Clicar **+ Novo personagem**, preencher nome `Francisco I`, dinastia `Casa Valois`, `1494` e `1547`, e salvar | **envio em andamento:** botão "Salvando…" desativado e aviso de envio |
| 4 | Aguardar | **envio com sucesso:** listagem com 7 cartões, Francisco I destacado, mensagem com PER-0007 |
| 5 | Recarregar a página (F5) | Francisco I continua lá: o dado está no servidor |
| 6 | Em `/painel.html`, clicar **Remover** em Henrique VII → **Remover definitivamente** | "Removendo…", depois indicadores **6 · 4 · 3 · 15** e "4 relações desfeitas" |
| 7 | Abrir `/cadastro-personagem.html` e `/personagens.html` em abas separadas e **parar o servidor** (`Ctrl+C`) | as páginas continuam abertas |
| 8 | Na listagem, clicar **Atualizar lista** | **erro na consulta:** mensagem e "Tentar novamente"; os cartões continuam na tela |
| 9 | No cadastro, preencher nome `Luís XIV` e salvar | **erro no envio:** "O personagem não foi salvo…"; o que foi digitado continua no formulário |
| 10 | Ligar o servidor (`npm start`) e clicar **Tentar novamente** nas duas abas | a lista é atualizada; Luís XIV é salvo e aparece destacado na listagem |

### 7.3 Teste automatizado usado na preparação da entrega

O roteiro acima foi executado de forma automatizada, com o Google Chrome em modo headless
controlado pelo Puppeteer e o servidor real iniciado por `npm start`: **62 verificações, todas
aprovadas em três execuções seguidas, sem nenhum erro de JavaScript nas páginas**. O servidor foi
realmente desligado e religado durante o teste. O mesmo roteiro verificou casos que não se
reproduzem facilmente à mão: erro 500, tempo limite esgotado, resposta que não é JSON e falha no
meio da remoção em cascata, simulando as respostas da rede; e entidade removida e nome cadastrado
em outra aba, alterando o servidor com a página aberta. O script do roteiro não faz parte do
repositório.

---

## 8. Evidências

Diretório: **`/docs/evidencias/etapa-05/`** — 13 capturas, todas em **1440 × 900** exceto a
`13` (**390 × 844**, smartphone). Nas capturas de carregamento (`01`, `04`, `07`), a resposta do
servidor foi segurada por 1,5 segundo pelo roteiro, para a imagem sair nítida.

| Arquivo | O que demonstra |
|---|---|
| `01-consulta-carregando.png` | **carregamento** — consulta em andamento |
| `02-consulta-sucesso.png` | **consulta e sucesso** — 6 cartões vindos do servidor |
| `03-consulta-erro.png` | **erro** — servidor desligado; cartões mantidos e "Tentar novamente" |
| `04-envio-carregando.png` | **carregamento** — `POST` em andamento, botão "Salvando…" |
| `05-envio-sucesso.png` | **operação submetida e sucesso** — Francisco I gravado (PER-0007) e destacado |
| `06-envio-erro-dados-mantidos.png` | **erro** — cadastro com servidor desligado; dados digitados mantidos |
| `07-remocao-carregando.png` | **carregamento** — remoção em andamento |
| `08-remocao-sucesso.png` | **operação submetida e sucesso** — cascata concluída, indicadores 6 · 4 · 3 · 15 |
| `09-remocao-erro.png` | **erro** — remoção com servidor desligado; indicadores sem alteração |
| `10-envio-recuperado.png` | **recuperação** — "Tentar novamente" salvou Luís XIV depois de religar o servidor |
| `11-aberta-sem-servidor.png` | **situação inválida** — página aberta por duplo clique, com a orientação |
| `12-grafo-com-dados-do-servidor.png` | **consulta** — grafo desenhado com os dados do servidor |
| `13-smartphone-consulta-erro.png` | erro em 390px, sem rolagem horizontal — a responsividade da Etapa 03 preservada |

---

## 9. O que fica para as próximas etapas

- Substituir o json-server pela **API REST** com persistência, conforme o item 11 da proposta.
- **Edição** de entidades: o botão "Editar" ainda leva ao formulário em branco.
- Tornar interativos o **login** e o **cadastro de relação**, que continuam estáticos.
- Ligar os **filtros do grafo**, que continuam sem efeito sobre o desenho.
