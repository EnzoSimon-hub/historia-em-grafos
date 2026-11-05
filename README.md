# História em Grafos

> Aplicação Web para registro, organização e exploração visual de conhecimento histórico representado como uma rede de conexões entre personagens, eventos e locais.

---

## Identificação

| | |
|---|---|
| **Aluno** | Enzo Simon |
| **Disciplina** | Tecnologia de Construção de Software 1 |
| **Professor** | Jaderson |
| **Semestre** | 2026/2 |
| **Repositório** | https://github.com/EnzoSimon-hub/historia-em-grafos |

---

## O problema

O conhecimento histórico é registrado e ensinado de forma **linear** — linhas do tempo, textos corridos, planilhas —, formato que esconde o que dá sentido à História: a **teia de relações** entre pessoas, acontecimentos e lugares. Perguntas naturalmente relacionais ("quais eventos foram causados por esta batalha?", "quem são os descendentes deste governante?") só podem ser respondidas hoje com leitura manual de várias fontes e cruzamento mental das informações.

**História em Grafos** ataca esse problema permitindo que o usuário cadastre não apenas os fatos, mas as **relações tipadas** entre eles, e navegue todo o acervo como um grafo interativo — substituindo o cruzamento manual por exploração visual.

---

## Objetivo

Permitir que um **curador** cadastre entidades históricas e as relações entre elas, e que qualquer **visitante** explore esse acervo como um grafo navegável, transformando consultas relacionais complexas em navegação visual.

---

## Como executar

Desde a Etapa 05 os dados vêm de um servidor simulado (json-server). É preciso ter o **Node.js**
instalado:

```bash
npm install
npm start
```

Depois, abra **http://localhost:3000** no navegador. Abrir os arquivos com duplo clique não
funciona mais, porque os módulos JavaScript e os dados dependem do servidor.

| Tela | O que experimentar |
|---|---|
| `/personagens.html` | consulta ao servidor, busca, filtro, ordenação e "Atualizar lista" |
| `/cadastro-personagem.html` | validação e envio do personagem ao servidor (`POST`) |
| `/painel.html` | indicadores e remoção em cascata no servidor (`DELETE`) |
| `/grafo.html` | grafo desenhado com os dados do servidor |

Para ver o **tratamento de erro**, pare o servidor com `Ctrl+C` com uma página aberta e tente
atualizar, salvar ou remover. Para **voltar ao acervo de exemplo**, pare o servidor, rode
`npm run restaurar` e ligue de novo com `npm start`. O roteiro completo de teste está em
[`docs/etapa-05.md`](docs/etapa-05.md#7-como-executar-e-testar).

---

## Stack pretendida

| Camada | Tecnologia |
|---|---|
| **Cliente** | React 19 · Vite · Tailwind CSS v4 · vis-network |
| **Servidor** | Java 21 · Spring Boot 4 · Spring Web MVC · Spring Security · Spring Data Neo4j |
| **Autenticação** | JSON Web Token (JJWT) |
| **Persistência** | Neo4j — banco de dados de grafos nativo (protocolo Bolt) |
| **Build** | Maven (servidor) · npm/Vite (cliente) |

As tecnologias podem ser ajustadas ao longo do semestre, mantida a coerência da solução: cliente Web em componentes, servidor com API REST e persistência orientada a grafos.

---

## Documentação

| Documento | Conteúdo |
|---|---|
| [`docs/proposta.md`](docs/proposta.md) | **Etapa 01 — Proposta e especificação do projeto.** Os 12 itens exigidos: problema, público-alvo, objetivo, funcionalidades, entidades do domínio, telas, operações, tecnologias, persistência e diagramas da solução. |
| [`docs/etapa-02.md`](docs/etapa-02.md) | **Etapa 02 — Protótipo estrutural com HTML semântico.** Funcionalidades implementadas, páginas criadas e decisões relacionadas à estrutura HTML. |
| [`docs/etapa-03.md`](docs/etapa-03.md) | **Etapa 03 — Interface responsiva com CSS.** Breakpoints, uso de Flexbox e Grid, escala de espaçamentos, decisões de responsividade e as 9 evidências em três viewports. |
| [`docs/etapa-04.md`](docs/etapa-04.md) | **Etapa 04 — Interatividade com JavaScript.** Três funcionalidades interativas, validações, situações inválidas tratadas, matriz de evidências, roteiro de teste e 14 capturas. |
| [`docs/etapa-05.md`](docs/etapa-05.md) | **Etapa 05 — Modularização e comunicação assíncrona.** Serviço simulado, módulos, consulta, envio, tratamento de carregamento, sucesso e erro, matriz de evidências, roteiro de teste e 13 capturas. |

---

## Estrutura do repositório

```
historia-em-grafos/
├── README.md                          → este arquivo
├── package.json                       → comandos npm start e npm run restaurar
├── servidor/
│   └── acervo-inicial.json            → acervo de exemplo do servidor simulado
├── docs/
│   ├── proposta.md                    → proposta do projeto (Etapa 01)
│   ├── etapa-02.md                    → documentação do protótipo (Etapa 02)
│   ├── etapa-03.md                    → documentação da responsividade (Etapa 03)
│   ├── etapa-04.md                    → documentação da interatividade (Etapa 04)
│   ├── etapa-05.md                    → documentação da comunicação assíncrona (Etapa 05)
│   └── evidencias/
│       ├── etapa-03/                  → 9 capturas: 3 telas x 3 viewports
│       ├── etapa-04/                  → 14 capturas das funcionalidades interativas
│       └── etapa-05/                  → 13 capturas de consulta, envio, carregamento e erro
└── web/                               → protótipo da interface (Etapas 02 a 05)
    ├── index.html                     → página inicial
    ├── grafo.html                     → grafo de conexões
    ├── personagens.html               → listagem
    ├── personagem.html                → detalhes
    ├── cadastro-personagem.html       → formulário de cadastro
    ├── cadastro-relacao.html          → formulário de vínculo
    ├── painel.html                    → painel administrativo
    ├── login.html                     → autenticação
    └── assets/
        ├── css/
        │   └── estilo.css             → folha de estilo única — layout, responsividade e estados
        └── js/
            ├── api.js                 → módulo de comunicação com o servidor (fetch)
            ├── acervo.js              → módulo de consultas e utilitários de texto
            ├── estados.js             → módulo de carregamento, sucesso e erro
            ├── personagens.js         → tela: consulta, pesquisa, filtro e ordenação
            ├── cadastro-personagem.js → tela: validação e envio ao servidor
            ├── painel.js              → tela: painel dinâmico e remoção em cascata
            ├── grafo.js               → tela: grafo de conexões desenhado a partir do acervo
            └── vendor/
                └── cytoscape.min.js   → biblioteca Cytoscape.js 3.34.3 (MIT), cópia local
```

---

## Entregas por etapa

| Etapa | Descrição | Tag | Status |
|---|---|---|---|
| **01** | Proposta e especificação do projeto | `etapa-01` | ✅ Entregue |
| **02** | Protótipo estrutural com HTML semântico | `etapa-02` | ✅ Entregue |
| **03** | Interface responsiva com CSS | `etapa-03` | ✅ Entregue |
| **04** | Interatividade com JavaScript | `etapa-04` | ✅ Entregue |
| **05** | Modularização e comunicação assíncrona | `etapa-05` | ✅ Entregue |

---

## Status do projeto

O repositório encontra-se na **fase de prototipação da interface**. A Etapa 01 entregou a
definição do problema e a especificação funcional; a Etapa 02 entregou a primeira interface
Web, construída com HTML semântico e sem comportamento dinâmico; a Etapa 03 torna essa
interface responsiva — mesma estrutura HTML, adaptada de 1440px a 390px apenas com CSS; a
Etapa 04 acrescenta comportamento com JavaScript: busca, validação, inclusão e remoção sobre
dados mantidos no navegador; a Etapa 05 organiza o código em módulos e passa a buscar e enviar os
dados de forma assíncrona a um servidor simulado, tratando carregamento, sucesso e erro.

O código do cliente e do servidor descritos na *Stack pretendida* será incorporado nas etapas
seguintes, conforme o desenvolvimento incremental previsto no plano de ensino.
