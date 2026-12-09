# ETAPA 08 — Aplicação com Framework Front-end

**Aplicação:** História em Grafos
**Aluno:** Enzo Simon
**Disciplina:** Tecnologia de Construção de Software 1
**Professor:** Jaderson
**Data:** 08/12/2026

---

## Sumário da entrega

| Exigência do enunciado | Onde é atendida |
|---|---|
| Interface final com framework/biblioteca moderna | **React 19** + Vite + React Router + vis-network, na pasta **`cliente/`** (itens 1 e 2) |
| 1. Componentização | item 3.1: 14 telas (17 rotas) e 22 componentes reutilizáveis em `componentes/`, cada um num arquivo |
| 2. Reutilização de componentes | item 3.2 |
| 3. Comunicação entre componentes | item 3.3: props, callbacks, children, contexto e URL |
| 4. Gerenciamento de estado | item 4: estado local, hooks próprios, dois contextos com `useReducer`, URL, `localStorage` |
| 5. Consumo da API própria | item 5: a API Spring Boot + Neo4j, completada nesta etapa |
| 6. Tratamento de estados de carregamento | item 8 |
| 7. Tratamento de erros | item 8 |
| 8. Formulários | item 9 |
| 9. Atualização da interface após CRUD | item 10 |
| **Explicar como o framework organiza componentes e estado** | itens 3 e 4 |
| **Entrega:** jornada consultar → visualizar → criar → editar → excluir usando a API | item 11, com o teste `cliente/src/jornada.test.jsx` (que percorre esses cinco passos) e as capturas 04–15 |

Foi mantido o padrão das etapas anteriores: tag **`etapa-08`**, documento **`/docs/etapa-08.md`** e
evidências em **`/docs/evidencias/etapa-08/`**. O site das Etapas 02–05 (`web/` + json-server)
continua no repositório, intacto, como registro daquelas entregas.

---

## 1. Escopo da etapa

A Etapa 08 é a última e entrega **o sistema inteiro da proposta (Etapa 01)**, agora em React e
consumindo a API real. As cinco telas da proposta (seção 7) existem:

| Tela da proposta | Onde está | Quem usa |
|---|---|---|
| 7.1 Login do curador | janela "Entrar como curador", aberta pelo botão **Entrar** do cabeçalho | curador |
| 7.2 Visão geral (dashboard): contagens, listagens com busca, Novo/Editar/Remover | `/painel` (números + tabela de todas as entidades) e as listas `/personagens`, `/eventos`, `/locais` | todos leem; o curador edita e exclui |
| 7.3 Grafo de conexões | `/grafo` | todos |
| 7.4 Painel de detalhe da entidade (atributos + conexões agrupadas) | as fichas `/personagens/:id`, `/eventos/:id`, `/locais/:id`, e o painel lateral do grafo | todos; Editar, Remover e Criar relação só para o curador |
| 7.5 Formulários de cadastro, edição e vínculo; confirmação de remoção | `/…/novo`, `/…/:id/editar`, `/relacoes/nova` e o diálogo de exclusão | curador |

Além delas, `/` é a **página inicial** do site das Etapas 02–05 (`web/index.html`): apresentação, os
números do acervo e atalhos. A proposta descreve os formulários como janelas modais e o dashboard
com abas; aqui eles viraram rotas próprias (cada uma com endereço, que funciona com o botão Voltar)
e um filtro por tipo na tabela do painel.

- **Personagens, eventos e locais:** listar com busca por nome, ver a ficha, criar, editar e excluir.
- **Relações:** cada ficha mostra **todas** as conexões da entidade (as 15 regras do catálogo da proposta:
  `PAI_DE`, `LUTOU_CONTRA`, `GOVERNOU`, `PARTICIPOU_DA`, `HOUVE_A`…), agrupadas por tipo e direção.
  O curador cria relações (só com os tipos que o catálogo permite para aquele par) e as remove.
- **Grafo:** o acervo inteiro desenhado como rede, com filtro por espécie e detalhes ao clicar.
- **Login:** leitura é pública; para escrever, o curador entra com usuário e senha. Os botões de
  escrita só aparecem para ele.

A jornada pedida (consultar → visualizar → criar → editar → excluir) existe para personagens,
eventos e locais, e ainda há a jornada do curador: **entrar → consultar → visualizar → criar → editar → relacionar → ver no grafo →
excluir no painel → sair** (item 11).

### 1.1 O que a API ganhou nesta etapa

Para que todas as telas tivessem de onde ler, a API das Etapas 06–07 foi completada (mesmo padrão
de controlador, serviço, validação e erros `problem+json`; 112 testes no total):

| Rota nova | Para quê |
|---|---|
| `POST /api/sessao` | login do curador; devolve `{usuario, token, expiraEm}` (token JWT de 2 horas) |
| `GET/POST/PUT/DELETE /api/locais…` | CRUD de locais (mesmo contrato de eventos) |
| `GET /api/relacoes/tipos` | o catálogo: cada tipo com a espécie de origem e de destino |
| `GET /api/relacoes?entidade=` · `PUT /api/relacoes` · `DELETE /api/relacoes?origem&tipo&destino` | ver, criar e remover relações |
| `GET /api/grafo` | todos os nós e arestas, numa resposta só |

Leitura continua pública. Toda escrita exige `Authorization: Bearer <token>`; sem token, ou com
token vencido, a resposta é **401**.

## 2. Por que React

- **Já estava previsto:** a proposta da Etapa 01 lista React + Vite como cliente.
- **Componentes são funções JavaScript** que devolvem a interface (JSX). Não há uma linguagem de
  template separada, o que facilita ler e explicar o código.
- **O estado é explícito:** cada dado que muda a tela é declarado com um *hook* (`useState`,
  `useReducer`). Quando ele muda, o React redesenha só os componentes afetados.
- **O ecossistema é pequeno, mas suficiente:** além do React, o projeto usa **React Router** (uma
  tela por endereço), **Vite** (servidor de desenvolvimento, proxy para a API e build) e
  **vis-network** (desenho do grafo com física, a biblioteca prevista na proposta). Não foram usadas
  bibliotecas de estado (Redux, TanStack Query), para que carregamento, erro e atualização ficassem
  visíveis no próprio código.
- **Uma troca em relação à proposta (seção 9):** o visual usa o **CSS próprio da Etapa 03** em vez
  de Tailwind, para que a interface final tenha a mesma aparência das telas já entregues. O resto da
  seção 9 foi usado como descrito: React, Vite, `fetch`, **vis-network** para o grafo e
  `localStorage` para a sessão.

---

## 3. Como o React organiza os componentes

No React, a interface é uma **árvore de componentes**. Cada componente é uma função que recebe dados
(**props**) e devolve o pedaço de tela que lhe cabe. Componentes maiores são montados com componentes
menores, como peças.

```
cliente/src/
├── main.jsx            ← ponto de entrada: desenha <App/> dentro de <div id="raiz">
├── App.jsx             ← roteador + provedor de avisos + provedor de sessão
├── rotas.jsx           ← mapa endereço → tela
├── api/                ← único lugar que chama a API (fetch, token, erros)
├── hooks/              ← estado reutilizável: useRecurso, useEnvio, useFormulario
├── contexto/           ← estado compartilhado: Avisos e Sessao
├── dominio/            ← regras puras: rota de cada entidade, contagens, conexões, catálogo
├── grafo/              ← conversão do grafo da API para o formato da vis-network
├── validacao/          ← regras dos formulários (as mesmas da API)
├── componentes/        ← peças reutilizáveis
├── paginas/            ← as telas
└── estilo.css          ← o CSS da Etapa 03 (ver item 12)
```

### 3.1 Árvore de componentes

```mermaid
flowchart TD
  App --> AvisosProvedor --> SessaoProvedor --> Rotas --> Layout
  Layout --> AreaDoCurador
  Layout --> ListaAvisos
  Layout --> JanelaLogin
  Layout --> Outlet[["Outlet: a tela da rota atual"]]

  Outlet --> Inicio
  Outlet --> TelaGrafo
  Outlet --> Painel
  Outlet --> ListaPersonagens
  Outlet --> FichaPersonagem
  Outlet --> SoCurador
  Outlet --> NaoEncontrada
  SoCurador --> EdicaoPersonagem
  SoCurador --> NovaRelacao

  Inicio --> NumerosDoAcervo
  Painel --> NumerosDoAcervo
  Painel --> BuscaPorNome
  Painel --> ConfirmarExclusao

  TelaGrafo --> Grafo
  TelaGrafo --> Legenda

  ListaPersonagens --> BuscaPorNome
  ListaPersonagens --> CartaoPersonagem
  ListaPersonagens --> Carregando
  ListaPersonagens --> MensagemErro
  ListaPersonagens --> ListaVazia

  FichaPersonagem --> Trilha
  FichaPersonagem --> FalhaDaConsulta
  FichaPersonagem --> ConfirmarExclusao
  FichaPersonagem --> Conexoes

  EdicaoPersonagem --> FormularioPersonagem
  FormularioPersonagem --> Campo
  FormularioPersonagem --> ResumoErros
  NovaRelacao --> Campo
  JanelaLogin --> Campo
```

`AreaDoCurador` e `Legenda` são peças internas, escritas no próprio arquivo de quem as usa
(`Layout.jsx` e `TelaGrafo.jsx`); as demais caixas são arquivos de `componentes/` ou `paginas/`.
Eventos e locais seguem exatamente o desenho de personagens (`ListaEventos`, `FichaEvento`,
`EdicaoEvento`, `FormularioEvento`, `CartaoEvento`; o mesmo para `…Local`), e as três fichas usam o
mesmo `Conexoes`.

| Telas (`paginas/`) | Rota |
|---|---|
| `Inicio` | `/` |
| `TelaGrafo` | `/grafo` (com `?ocultar=` para o filtro) |
| `Painel` | `/painel` (com `?nome=` e `?entidade=`) |
| `ListaPersonagens` · `ListaEventos` · `ListaLocais` | `/personagens` · `/eventos` · `/locais` (com `?nome=`) |
| `FichaPersonagem` · `FichaEvento` · `FichaLocal` | `/…/:id` |
| `EdicaoPersonagem` · `EdicaoEvento` · `EdicaoLocal` | `/…/novo` e `/…/:id/editar` (só curador) |
| `NovaRelacao` | `/relacoes/nova` (com `?origem=`; só curador) |
| `NaoEncontrada` | qualquer outro endereço |

As rotas estão em `cliente/src/rotas.jsx:23-43`, todas dentro do `Layout`, que desenha o cabeçalho,
o menu, a área do curador, os avisos e o rodapé uma vez só.

### 3.2 Reutilização

| Componente | O que faz | Usado em |
|---|---|---|
| `Layout` | cabeçalho, menu, área do curador, avisos, janela de login e rodapé | todas as telas |
| `Conexoes` | todas as relações de uma entidade, agrupadas; criar e remover (curador) | as 3 fichas |
| `NumerosDoAcervo` | os quatro cartões: personagens, eventos, locais, relações | início e painel |
| `SoCurador` | deixa passar o curador; para o visitante, abre a janela de login | 7 rotas de escrita |
| `Trilha` | migalhas (Personagens › Henrique VII) | fichas, edição e nova relação |
| `Carregando` | mensagem "Carregando…" | todas as telas e seções que consultam |
| `MensagemErro` | mensagem de erro + "Tentar de novo" | telas, seções e diálogos |
| `FalhaDaConsulta` | 404 → "não encontrado"; outro erro → `MensagemErro` | fichas e edição |
| `ListaVazia` | "Nenhum … encontrado" | listas, painel, grafo, rota protegida e "não encontrado" |
| `BuscaPorNome` | campo de busca | as 3 listas e o painel |
| `ConfirmarExclusao` | `<dialog>` de confirmação | as 3 fichas e o painel |
| `Campo` | rótulo + controle + ajuda + erro, ligados por acessibilidade | todos os formulários |
| `ResumoErros` | mensagem geral no topo do formulário | os 3 formulários de entidade e a nova relação |
| `FormularioPersonagem` / `…Evento` / `…Local` | o mesmo formulário para **criar** e **editar** | `/novo` e `/:id/editar` |

A reutilização também vale para o estado: os três *hooks* próprios (item 4.2) são usados por todas
as telas que consultam ou enviam dados, e as regras puras de `dominio/` (por exemplo `rotaDa`, que
sabe que `LOC-0002` abre `/locais/LOC-0002`) servem ao grafo, ao painel, às conexões e à nova relação.

### 3.3 Comunicação entre componentes

| Mecanismo | Direção | Exemplo no código |
|---|---|---|
| **Props** | pai → filho | a ficha entrega o id a `<Conexoes entidadeId={personagem.id} />` (`FichaPersonagem.jsx:78`); o início entrega o grafo a `<NumerosDoAcervo grafo={dados} />` |
| **Callbacks** (funções passadas como props) | filho → pai | o `Grafo` avisa qual nó foi tocado com `aoEscolher` e a tela mostra os detalhes (`TelaGrafo.jsx:65`); `FormularioPersonagem` chama `aoEnviar(entrada)` (`EdicaoPersonagem.jsx:37` e `:78`) e a página decide se cria ou atualiza (`useEnvio(personagens.criar)` na linha 22; `personagens.atualizar` na linha 52) |
| **Children** | pai encaixa conteúdo no filho | `<SoCurador><EdicaoPersonagem /></SoCurador>` (`rotas.jsx:29`); `<Campo rotulo="Nome"><input/></Campo>` |
| **Contexto** | qualquer tela ↔ `Layout` | a ficha chama `avisar('Personagem excluído.')` e quem mostra é o `ListaAvisos` do `Layout`; o `SoCurador` chama `abrirJanela(…)` e quem abre é a `JanelaLogin` do `Layout` (`Layout.jsx:36-37`) |
| **URL** | tela → tela | a busca vai para `?nome=` e a lista lê de lá; a ficha abre `/relacoes/nova?origem=PER-0002` e a nova relação já vem com a origem escolhida |

---

## 4. Como o React organiza o estado

**Estado** é qualquer dado que, quando muda, deve mudar a tela. No React, o estado é guardado por
*hooks*, funções que começam com `use` e só podem ser chamadas dentro de componentes. Quando um
estado muda, o React chama de novo a função do componente e atualiza na página só o que mudou.

A aplicação usa cinco níveis, do mais local para o mais global:

### 4.1 Estado local — `useState`

É o estado que só um componente precisa. Exemplos: o texto digitado na busca (`BuscaPorNome`), qual
nó do grafo está selecionado (`escolhido` em `TelaGrafo`), qual entidade o painel vai excluir
(`excluindo` em `Painel`) e os valores de cada formulário. Os formulários são **controlados**: cada
`<input>` mostra `valores.nome` e, a cada tecla, `onChange` grava o novo texto no estado.

### 4.2 Hooks próprios — estado reutilizável

Três *hooks* escritos para o projeto juntam `useState`, `useEffect` e `useRef` num pacote que as
telas usam:

| Hook | Guarda | Usado para |
|---|---|---|
| `useRecurso(carregar, dependências)` (`hooks/useRecurso.js:16`) | `dados`, `carregando`, `erro` e `recarregar()` | toda consulta à API |
| `useEnvio(ação)` (`hooks/useEnvio.js:14`) | `enviando`, `erro`, `errosDeCampo` e `enviar()` | entrar, criar, salvar, excluir, relacionar |
| `useFormulario(...)` (`hooks/useFormulario.js:12`) | valores digitados, erros de validação e `definir()` para mudar vários campos de uma vez | todos os formulários |

Uso típico, numa ficha:

```jsx
const { dados: personagem, carregando, erro, recarregar } =
  useRecurso(() => personagens.buscar(id), [id]);
```

- **Quando o `id` da URL muda,** a consulta é refeita sozinha.
- **Resposta atrasada:** se a resposta da ficha anterior chegar depois, ela é **descartada**
  (`useRecurso.js:23-32`, a variável `vigente`), e o estado guarda de qual consulta ele é
  (`useRecurso.js:38`). Assim a ficha de A nunca aparece no lugar da de B.
- **Duplo clique:** o `useEnvio` ignora um segundo envio enquanto o primeiro não termina
  (`useEnvio.js:19`).

### 4.3 Estado compartilhado — Context + `useReducer`

Dois estados são criados numa tela e usados em outra, longe na árvore. Passá-los por props
atravessaria componentes que não têm nada a ver com eles. Por isso o projeto usa dois **contextos**,
montados do mesmo jeito:

| | Avisos (`contexto/Avisos.jsx`) | Sessão (`contexto/Sessao.jsx`) |
|---|---|---|
| Canal (`createContext`) | linha 11 | linha 19 |
| *Reducer* (função pura: estado + ação → estado novo) | `avisosReducer`, linha 14: `adicionar`, `remover` | `sessaoReducer`, linha 50: `entrar`, `sair`, `abrirJanela`, `fecharJanela` |
| Provedor com `useReducer` | `AvisosProvedor`, linhas 25-26 | `SessaoProvedor`, linhas 65-67 |
| Hook para as telas | `useAvisos()` → `avisar(texto)` (linha 50) | `useSessao()` → `curador`, `entrar`, `sair`, `abrirJanela` (linha 113) |
| Efeito colateral | cada aviso some sozinho em 4 s | guarda a sessão no `localStorage`; encerra a sessão quando o token vence |

Com o contexto de sessão, qualquer componente sabe se há curador logado com uma linha:
`const { curador } = useSessao();`. É assim que as fichas, as listas, o painel e as conexões
escondem os botões de escrita do visitante (por exemplo `FichaPersonagem.jsx:52` e
`Conexoes.jsx:40,57`).

### 4.4 A URL como estado

O texto da busca (`?nome=Henrique`), as espécies ocultas no grafo (`?ocultar=Local`), o filtro do
painel (`?entidade=Evento`) e a origem da nova relação (`?origem=PER-0002`) ficam na própria URL,
lidos com `useSearchParams`. Assim, recarregar a página, usar o botão Voltar ou mandar o link para
alguém mantém o que estava na tela. O `id` de cada ficha também vem da URL (`useParams`).

### 4.5 `localStorage` — a sessão sobrevive ao recarregar

A sessão do curador (`{usuario, token, expiraEm}`) é gravada no `localStorage`
(`Sessao.jsx:76-78`) e relida ao abrir a página (`lerSessaoGuardada`, linha 33). Se o que estiver
guardado for lixo (JSON quebrado, campos faltando, prazo vencido), a página abre como visitante e a
chave é apagada. Se o navegador bloquear o armazenamento, a sessão funciona só na memória, sem
quebrar a página (`Sessao.jsx:21-30`).

### 4.6 Onde o estado **não** fica

Não há uma cópia global do acervo no navegador. A **API é a fonte da verdade**: cada tela pede à
API o que precisa e, depois de uma alteração, pede de novo (item 10). Isso evita que a tela mostre um
dado que o banco já não tem.

---

## 5. Login do curador

| Passo | O que acontece | Código |
|---|---|---|
| Entrar | o botão **Entrar** do cabeçalho abre a `JanelaLogin` (um `<dialog>`); usuário e senha vão para `POST /api/sessao` | `JanelaLogin.jsx:19`, `api/sessao.js` |
| Senha errada | a API responde 401 e a mensagem dela aparece dentro da janela | captura 06 |
| Sessão aberta | `entrar(sessao)` no reducer; o cabeçalho passa a mostrar "Curador: …" e **Sair** | `Layout.jsx:53` (`AreaDoCurador`) |
| Token em toda escrita | o provedor liga a sessão ao cliente HTTP (`ligarSessao`), que acrescenta `Authorization: Bearer <token>` a cada requisição | `Sessao.jsx:80`, `api/cliente.js:39,51` |
| Rota de escrita sem login | `SoCurador` mostra "Esta tela é do curador" e abre a janela | `SoCurador.jsx:14-28` |
| Token vencido com a página aberta | um temporizador encerra a sessão no horário de `expiraEm` e avisa "Sua sessão expirou. Entre de novo." | `Sessao.jsx:90-99`; captura 19 |
| API recusa o token (401) | `api/cliente.js:83` chama `aoRecusar`: a sessão acaba e a janela abre com o texto da API. **O formulário continua na tela com o que foi digitado**: o curador entra de novo e clica em Salvar outra vez | `Sessao.jsx:82-86`; teste `sessão vencida no meio da edição mantém o que foi digitado` |
| Sair | `sair()` apaga a sessão e o `localStorage`; os botões de escrita somem | `Layout.jsx:67` |

Esconder botões não é a proteção: quem protege é a API, que recusa toda escrita sem token válido.
Os botões somem para que o visitante não veja ações que não pode fazer.

## 6. Grafo de conexões

A tela `/grafo` desenha o acervo inteiro (nós = personagens, eventos e locais; arestas = relações)
com **vis-network**, como prevê a proposta (seções 7.3 e 9).

- **A conversão é pura e testada à parte.** `paraElementos(grafo, ocultas)` (`grafo/elementos.js:76`)
  transforma a resposta de `GET /api/grafo` nos nós e arestas da vis-network, com as formas da
  proposta: personagem = caixa com a borda na cor da dinastia, evento = círculo laranja, local =
  elipse verde; rótulo com nome e anos, data ou tipo do local. Arestas que tocam um nó oculto pelo
  filtro, ou um nó que não veio na resposta, são descartadas.
- **Física:** os nós se repelem e cada aresta puxa como uma mola (`forceAtlas2Based`,
  `componentes/Grafo.jsx:16-23`). Arrastar um nó arrasta os vizinhos, e a rede se acomoda de novo
  ao soltar. A semente fixa (`randomSeed`) faz o desenho sair igual a cada abertura. Também há
  zoom com a roda do mouse e arraste do fundo.
- **A vis-network vive num `useEffect`** (`componentes/Grafo.jsx:51-79`). O React só desenha uma
  `<div>`; o efeito entrega essa `<div>`, os nós e as arestas à biblioteca, registra os cliques (nó,
  aresta, fundo) e, ao sair da tela ou quando os elementos mudam, chama `rede.destroy()`. É o padrão
  do React para usar uma biblioteca que desenha por conta própria.
- **Destaque:** clicar num nó deixa ele e os vizinhos acesos e apaga o resto (`acender`, linha 57).
- **Filtro na URL:** as caixas Personagens / Eventos / Locais gravam `?ocultar=` (`TelaGrafo.jsx:30-39`),
  e os elementos são recalculados com `useMemo` só quando os dados ou o filtro mudam (linhas 31-32).
- **Detalhes:** clicar num nó mostra os atributos e o link **Abrir ficha**; clicar numa aresta mostra
  "A TIPO → B" e a descrição.
- **Acessibilidade:** o canvas não é lido por leitores de tela, então abaixo dele há
  **Relações em texto**, com uma linha por aresta ("Henrique VII PAI_DE → Henrique VIII").

## 7. Consumo da API própria

- **`cliente/src/api/cliente.js`** é o **único** arquivo que chama `fetch`. A função `requisitar`
  (linha 55):
  - envia e recebe JSON, com o token quando há sessão (linha 51);
  - tem um limite de tempo de 8 s (`AbortController`, linha 58);
  - transforma toda falha num **`ErroDaApi`** (linha 15) com `status`, `mensagem` pronta para a
    tela e `campos` (os erros de validação do 400, linhas 105-109);
  - num 401 fora do login, avisa a sessão (linha 83).
- **`api/personagens.js`, `eventos.js`, `locais.js`, `relacoes.js`, `grafo.js` e `sessao.js`** expõem
  uma função por rota (`listar`, `buscar`, `criar`, `atualizar`, `remover`, `daEntidade`, `vincular`,
  `desvincular`, `entrar`…). As telas importam essas funções e não conhecem URLs nem códigos HTTP.
- **Proxy:** a API roda na porta 8080 e não libera CORS. O Vite (porta 5173) repassa tudo o que
  começa com `/api` para ela (`cliente/vite.config.js:6-11`). Para o navegador, cliente e API estão
  no mesmo endereço.

| Tela | Rotas da API usadas |
|---|---|
| Início | `GET /api/grafo` (para os números) |
| Grafo | `GET /api/grafo` |
| Painel | `GET /api/grafo`; `DELETE /api/personagens/{id}`, `/api/eventos/{id}` ou `/api/locais/{id}` |
| Listas | `GET /api/personagens?nome=` · `/api/eventos?nome=` · `/api/locais?nome=` |
| Fichas | `GET /api/{recurso}/{id}`, `GET /api/relacoes?entidade={id}`, `DELETE /api/relacoes?…`, `DELETE /api/{recurso}/{id}` |
| Criar / editar | `POST /api/{recurso}`, `GET` e `PUT /api/{recurso}/{id}` |
| Nova relação | `GET /api/relacoes/tipos`, `GET /api/grafo`, `PUT /api/relacoes` |
| Login | `POST /api/sessao` |

## 8. Carregamento e erros

| Situação | O que a tela mostra | Evidência |
|---|---|---|
| Consulta em andamento | "Carregando personagens…", "Carregando grafo…", "Carregando acervo…" (`Carregando`) | `17-carregando.png` |
| Lista vazia | "Nenhum personagem encontrado." e, se havia busca, "Mostrar todos" | teste `lista vazia com busca…` |
| Acervo vazio no grafo / filtro sem espécie | "O acervo está vazio." / "Nenhuma espécie selecionada." | testes de `TelaGrafo.test.jsx` |
| **API desligada** (o proxy responde 5xx sem JSON) | "Não foi possível falar com a API. Confira se ela está ligada (porta 8080)." + **Tentar de novo** — no grafo, no início, no painel e nas listas | `18-api-desligada.png` |
| API não responde em 8 s | "A API demorou demais para responder. Tente novamente." | teste `tempo esgotado…` |
| Ficha de id inexistente (404) | "Personagem não encontrado." + "Voltar para a lista"; na edição, o formulário **não** aparece | teste `id inexistente…` |
| Dados inválidos (400) | o erro aparece **embaixo do campo** que a API apontou | teste `400 do servidor…` |
| Conflito (409) | a mensagem da API no topo do formulário | teste `409 aparece no resumo…` |
| Senha errada (401 no login) | a mensagem dentro da janela de login | `06-login-erro.png` |
| Sessão vencida com a página aberta | aviso "Sua sessão expirou. Entre de novo."; o formulário mantém o que foi digitado | `19-sessao-expirada.png` |
| Token recusado numa escrita (401) | a janela de login abre com o motivo; depois de entrar, o formulário ainda tem o que foi digitado | testes `escrita recusada com 401…` e `sessão vencida no meio da edição…` |
| Falha ao excluir | a mensagem aparece dentro do diálogo, e a tela continua | teste `falha ao excluir…` |
| Falha só nas conexões | a seção mostra o erro com **Tentar de novo**, e os atributos continuam visíveis | teste `falha só nas conexões…` |
| Endereço desconhecido | "Página não encontrada" | teste `rota desconhecida…` |
| Salvando / excluindo / entrando | botão desabilitado com "Salvando…", "Excluindo…" ou "Entrando…" | teste `duplo clique em Salvar…` |

## 9. Formulários e validação

- **O mesmo componente serve para criar e editar.** Na edição, ele recebe os valores atuais em
  `inicial`; a página decide se chama `criar` (POST) ou `atualizar` (PUT).
- **A validação no navegador usa as mesmas regras e mensagens da API**
  (`cliente/src/validacao/regras.js`). Assim o usuário é avisado antes de enviar:
  - personagem (linha 42): nome obrigatório, de 2 a 120 caracteres; dinastia e região até 80; anos
    inteiros entre −3000 e o ano atual; morte não anterior ao nascimento;
  - evento (linha 55): nome obrigatório, de 2 a 120; data até 40; descrição até 500, com contador;
  - local (linha 113): nome obrigatório, de 2 a 120; tipo até 40; descrição até 500;
  - relação (linha 64): origem, tipo e destino obrigatórios; descrição até 300, com contador;
  - login (linha 106): usuário e senha obrigatórios.
- **A nova relação só oferece o que o catálogo permite.** O tipo fica desabilitado até haver origem
  e mostra só os tipos aceitos para a espécie dela (`dominio/catalogo.js:9`); o destino mostra só as
  entidades da espécie certa (`catalogo.js:15`). Trocar a origem ou o tipo limpa o que deixou de
  valer, com `definir()` (`NovaRelacao.jsx:66,71`). Captura 11.
- **Quando há erro**, o topo do formulário diz "Corrija os campos destacados." e o foco vai para o
  primeiro campo inválido (`useFormulario.js:26`). Cada erro fica ligado ao seu campo por
  `aria-describedby`, então leitores de tela também o anunciam.
- **A API valida de novo.** Se ela recusar (400), a mensagem dela aparece no mesmo campo.
- **Os campos de ano são campos de texto.** Um campo `type="number"` devolveria vazio para
  "1491.5" e o valor digitado sumiria sem aviso; como texto, a regra "deve ser um número inteiro"
  consegue avisar. Ano em branco é enviado como `null` (data desconhecida).

Evidência: `08-criar-erros-validacao.png`.

## 10. Atualização da interface após CRUD

A tela sempre volta a buscar na API depois de uma alteração, em vez de "remendar" uma cópia local:

| Operação | O que acontece depois | Código |
|---|---|---|
| Criar | aviso "Personagem criado." e navegação para a ficha nova, que é carregada da API | `EdicaoPersonagem.jsx:27-28` |
| Editar | aviso "Personagem atualizado." e volta para a ficha, recarregada | `EdicaoPersonagem.jsx:56-57` |
| Excluir na ficha | aviso "Personagem excluído." e volta para a lista, que é consultada de novo | `FichaPersonagem.jsx:30-31` |
| Excluir no painel | aviso "… excluído do acervo." e `recarregar()` do grafo: **números e tabela mudam juntos** | `Painel.jsx:61-63` |
| Criar relação | aviso "Relação salva." e navegação para a ficha da origem, que mostra a conexão nova | `NovaRelacao.jsx:76-77` |
| Remover relação | aviso "Relação removida." e `recarregar()` **só da seção de conexões**; o resto da ficha não pisca | `Conexoes.jsx:29-30` |

Eventos e locais fazem o mesmo nos seus arquivos. Evidências: `09`, `12` e `15`.

## 11. As jornadas completas

Com o banco e a API ligados, as jornadas foram percorridas no navegador e fotografadas:

| Passo | Captura |
|---|---|
| Página inicial com os números do acervo | `01-inicio.png` |
| O acervo como rede; detalhe de Henrique VII | `02-grafo.png`, `03-grafo-detalhe.png` |
| **Consultar** a lista de personagens | `04-lista-personagens.png` |
| **Visualizar** a ficha de Henrique VIII com todas as conexões (visitante: sem botões de escrita) | `05-ficha-conexoes.png` |
| Entrar como curador: senha errada, depois certa (os botões aparecem) | `06-login-erro.png`, `07-curador-logado.png` |
| **Criar** Ana Bolena: primeiro com erros, depois com sucesso | `08-criar-erros-validacao.png`, `09-criar-sucesso.png` |
| Relacionar Ana Bolena à Reforma Inglesa (`PARTICIPOU_DA`) | `11-nova-relacao.png`, `12-ficha-com-relacao.png` |
| **Editar** o nome para "Ana Bolena, rainha consorte" | `10-editar.png` |
| **Excluir** no painel, com a confirmação que conta as relações | `13-painel.png`, `14-painel-confirmar-exclusao.png`, `15-painel-apos-excluir.png` |
| A mesma interface para locais | `16-locais.png` |

A exclusão de Ana Bolena também apagou a relação dela (a API apaga as arestas junto com o nó), e o
banco voltou ao acervo de exemplo: 6 personagens, 4 eventos, 3 locais e 19 relações.

As jornadas também rodam como **teste automatizado** (`cliente/src/jornada.test.jsx`). Nele, uma
API em memória gera ids, cria relações e apaga em cascata como a real, e o teste clica pela
interface: entra como curador, **consulta** a lista e **visualiza** a ficha de Henrique VII, **cria**
Jaime I, **edita** a dinastia dele, cria a relação `PAI_DE` com Henrique VII, confere a ficha e a
linha "Jaime I PAI_DE → Henrique VII" no grafo, **exclui** no painel (com o aviso de "1 relação") e
sai. Outro teste visita as 9 telas públicas como visitante e confere que **nenhum** botão de escrita
aparece.

## 12. Visual

O visual é o mesmo do site das Etapas 02–05. O `cliente/src/estilo.css` é uma cópia de
`web/assets/css/estilo.css` com uma única adaptação: as regras `body > header` e `body > footer`
viraram `#raiz > header` e `#raiz > footer`, porque o React desenha a página dentro de
`<div id="raiz">`. O que é novo (avisos flutuantes, diálogos, área do curador, janela de login,
tela do grafo, números do acervo, filtros do painel) está no fim do arquivo, em blocos comentados.
As cores do grafo (uma por dinastia, uma para eventos e uma para locais) são as do site da Etapa 05 e
do `estilo.css`, repetidas em `grafo/elementos.js` porque a vis-network desenha em `<canvas>` e não lê CSS.
A cópia, em vez de um import de `web/`, deixa o site antigo congelado.

---

## 13. Como executar e testar

### 13.1 Executar

São três processos, em três terminais, a partir da raiz do repositório:

```powershell
# 1. Banco
docker compose up -d --wait

# 2. API (Java 21) — antes, crie api/config/local.properties a partir do local.exemplo.properties
cd api
.\mvnw.cmd spring-boot:run

# 3. Cliente React
cd cliente
npm install
npm run dev
```

Depois, abra **http://localhost:5173**. Para escrever, clique em **Entrar** e use o usuário e a senha
de `api/config/local.properties`. Para gerar a versão de produção, use `npm run build` (em
`cliente/dist/`); `npm run preview` serve essa versão com o mesmo proxy.

### 13.2 Testes automatizados

```powershell
cd cliente
npm test
```

São **194 testes em 25 arquivos** (Vitest + Testing Library, com o `fetch` simulado e uma vis-network
falsa, porque o ambiente de teste não tem canvas), todos passando. A saída completa está em
`evidencias/etapa-08/testes.txt`.

| Arquivo | O que verifica |
|---|---|
| `api/cliente.test.js` | conversão de cada resposta (200, 204, 400 com campos, 401, 404/409/503, API inacessível, tempo esgotado) e o token no cabeçalho |
| `api/recursos.test.js` | método, endereço e corpo de cada função de rota |
| `hooks/useRecurso.test.js`, `hooks/useEnvio.test.js` | carregando → dados/erro, recarregar, resposta atrasada descartada, duplo envio ignorado |
| `contexto/Avisos.test.jsx`, `contexto/Sessao.test.jsx` | os dois reducers; avisos que somem; sessão guardada, lixo no `localStorage`, sessão que vence |
| `componentes/JanelaLogin.test.jsx`, `componentes/SoCurador.test.jsx` | login certo e errado; 401 numa escrita; rotas protegidas; formulário mantido após a sessão vencer |
| `componentes/Conexoes.test.jsx`, `dominio/*.test.js` | agrupamento das conexões; tipos e destinos permitidos pelo catálogo; remover relação |
| `grafo/elementos.test.js`, `paginas/TelaGrafo.test.jsx` | conversão para a vis-network (formas e cores da proposta), física configurada, destaque dos vizinhos, filtro, arestas descartadas, detalhes do nó e da aresta, erros |
| `componentes/componentes.test.jsx` | Trilha, MensagemErro, Campo, ConfirmarExclusao, BuscaPorNome… |
| `validacao/regras.test.js` | as regras de validação, uma a uma |
| `rotas.test.jsx` | início, menu marcado, rotas novas, rota protegida, página não encontrada |
| `paginas/*.test.jsx` | listas, busca, fichas, 404, criar, editar, excluir, locais, nova relação, início e painel |
| `jornada.test.jsx` | a jornada do curador (consultar → visualizar → criar → editar → relacionar → excluir) e as 9 telas vistas pelo visitante |

---

## 14. Matriz de evidências

| Requisito | Implementação (arquivo:linha) | Teste / captura |
|---|---|---|
| 1. Componentização | `cliente/src/paginas/` (14 telas), `cliente/src/componentes/` (22 componentes), `rotas.jsx:23-43` | árvore do item 3.1 |
| 2. Reutilização | `Conexoes.jsx:18` (3 fichas), `NumerosDoAcervo.jsx:4` (início e painel), `SoCurador.jsx:14` (7 rotas), `FormularioPersonagem.jsx` (criar e editar), `Campo.jsx` | `componentes.test.jsx`, `Conexoes.test.jsx`; capturas 05, 07 e 12 (mesmo `Conexoes`), 08 e 10 (mesmo formulário) |
| 3. Comunicação entre componentes | props `FichaPersonagem.jsx:78`; callbacks `TelaGrafo.jsx:65`, `EdicaoPersonagem.jsx:37,78`; children `rotas.jsx:29`; contexto `Avisos.jsx:50`, `Sessao.jsx:113`, `Layout.jsx:36-37`; URL `TelaGrafo.jsx:30-39` | `TelaGrafo.test.jsx`, `SoCurador.test.jsx`, `Avisos.test.jsx` |
| 4. Gerenciamento de estado | `useRecurso.js:16`, `useEnvio.js:14`, `useFormulario.js:12`, `Avisos.jsx:26` e `Sessao.jsx:67` (`useReducer`), `Sessao.jsx:76-78` (`localStorage`) | `useRecurso.test.js`, `useEnvio.test.js`, `Avisos.test.jsx`, `Sessao.test.jsx` |
| 5. Consumo da API própria | `api/cliente.js:55`, `api/*.js`, token `api/cliente.js:51`, proxy `vite.config.js:6` | `cliente.test.js`, `recursos.test.js`; capturas 01–17 e 19 com o cliente rodando contra a API real |
| 6. Estados de carregamento | `Carregando.jsx`, uso em todas as telas que consultam | captura 17; testes "mostra Carregando…" |
| 7. Tratamento de erros | `api/cliente.js:15,83,105-109`, `MensagemErro.jsx`, `FalhaDaConsulta.jsx`, `ResumoErros.jsx`, `Sessao.jsx:82-86` | capturas 06, 18 e 19; `cliente.test.js`, testes de 400/401/404/409/503 |
| 8. Formulários | `FormularioPersonagem.jsx`, `FormularioEvento.jsx`, `FormularioLocal.jsx`, `NovaRelacao.jsx`, `JanelaLogin.jsx`, `validacao/regras.js:42-113` | `regras.test.js`, `EdicaoPersonagem.test.jsx`, `NovaRelacao.test.jsx`, `JanelaLogin.test.jsx`; capturas 06, 08, 10 e 11 |
| 9. Atualização após CRUD | `EdicaoPersonagem.jsx:27-28,56-57`, `FichaPersonagem.jsx:30-31`, `Painel.jsx:61-63`, `NovaRelacao.jsx:76-77`, `Conexoes.jsx:29-30` | `jornada.test.jsx`, `Painel.test.jsx`; capturas 09, 12 e 15 |
| Explicação do framework | itens 3 e 4 deste documento | — |
| Jornada completa | item 11 | `jornada.test.jsx`; capturas 04–15 |

## 15. Evidências

Em `docs/evidencias/etapa-08/`, tiradas no Edge (automatizado com Playwright) com o cliente rodando
contra a API real, em janela de 1280×800. As telas mais longas foram capturadas inteiras, por isso
algumas imagens são mais altas. Três têm uma condição especial, anotada na tabela: a 17 (resposta
segurada para mostrar o carregamento), a 18 (API desligada) e a 19 (API religada com token de
1 minuto, para a sessão vencer durante a foto).

| Arquivo | Conteúdo |
|---|---|
| `01-inicio.png` | página inicial: apresentação, acervo em números (6 / 4 / 3 / 19) e atalhos |
| `02-grafo.png` | o acervo inteiro como rede, com filtro e legenda |
| `03-grafo-detalhe.png` | Henrique VII selecionado: vizinhos destacados e atributos ao lado |
| `04-lista-personagens.png` | lista vinda da API |
| `05-ficha-conexoes.png` | ficha de Henrique VIII com as 4 conexões, vista pelo visitante (sem botões de escrita) |
| `06-login-erro.png` | janela de login com senha errada: a mensagem da API |
| `07-curador-logado.png` | a mesma ficha com o curador logado: Editar, Excluir, Criar relação e Remover |
| `08-criar-erros-validacao.png` | nome vazio e morte antes do nascimento |
| `09-criar-sucesso.png` | ficha de Ana Bolena e o aviso "Personagem criado." |
| `10-editar.png` | formulário preenchido com os dados atuais, nome sendo alterado |
| `11-nova-relacao.png` | nova relação com a origem já escolhida pela ficha, tipo e destino filtrados pelo catálogo |
| `12-ficha-com-relacao.png` | ficha de Ana Bolena com a conexão nova e o aviso "Relação salva." |
| `13-painel.png` | painel do curador: números e tabela com a contagem de relações de cada entidade |
| `14-painel-confirmar-exclusao.png` | confirmação: "1 relação ligada a esta entidade também será apagada." |
| `15-painel-apos-excluir.png` | números e tabela já sem Ana Bolena, e o aviso "… excluído do acervo." |
| `16-locais.png` | lista de locais |
| `17-carregando.png` | "Carregando personagens…" (a resposta foi segurada por 3 s no navegador para a foto) |
| `18-api-desligada.png` | API parada: o proxy não tem a quem repassar e o grafo explica o que fazer |
| `19-sessao-expirada.png` | o token de 1 minuto venceu com o formulário preenchido: aviso, botão Entrar de volta e o texto digitado mantido |
| `testes.txt` | saída completa de `npm test` |
