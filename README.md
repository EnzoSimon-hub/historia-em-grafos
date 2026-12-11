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

### API REST e banco de dados (Etapas 06 a 08)

O servidor da aplicação fica em `api/`: Spring Boot 4 com banco de grafos Neo4j. É preciso ter o
**Docker Desktop** ligado e o **JDK 21**, com a variável `JAVA_HOME` apontando para ele; o Maven
não precisa ser instalado, porque o projeto traz o Maven Wrapper.

Antes da primeira subida, crie a configuração local do curador (fica fora do Git):

```bash
cp api/config/local.exemplo.properties api/config/local.properties
# edite curador.senha e token.chave (pelo menos 32 caracteres) em api/config/local.properties
```

Sem esse arquivo a API não sobe e avisa no log qual arquivo criar. Depois:

```bash
docker compose up -d --wait   # liga o Neo4j e espera ele ficar pronto
cd api
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

A API responde em **http://localhost:8080/api/**. Na primeira subida ela cria as restrições do
banco e carrega o acervo de exemplo. Os dados ficam no volume Docker `neo4j-dados` e sobrevivem a
reinicializações; `docker compose down -v` apaga tudo. Para testar, importe no Postman a
coleção [`docs/postman/historia-em-grafos.postman_collection.json`](docs/postman/historia-em-grafos.postman_collection.json)
ou rode `npx newman run docs/postman/historia-em-grafos.postman_collection.json`. Endpoints e
exemplos de requisição e resposta estão em [`docs/etapa-06.md`](docs/etapa-06.md); o modelo do
banco, as entidades, o relacionamento e a criação do banco, em [`docs/etapa-07.md`](docs/etapa-07.md).
Na coleção, troque as variáveis `usuario` e `senha` pelas do `local.properties` (no newman:
`--env-var usuario=... --env-var senha=...`).

**Contribuições (depois da Etapa 08).** Qualquer pessoa pode criar conta: novatos enviam mudanças
para uma fila de revisão, e o curador aprova, recusa, promove a confiável ou desfaz. A IA auditora
confere cada proposta no Wikidata; ela precisa de uma credencial do Claude no ambiente
(`ant auth login`, ou a variável `ANTHROPIC_API_KEY`). Sem credencial, a fila funciona normalmente e
o parecer aparece como "indisponível". Na aba **Configurações** do painel, o curador liga ou desliga
a auditoria automática, escolhe o modelo (Haiku, Sonnet ou Opus) e define um limite diário de
auditorias, sem reiniciar a API. Rotas, telas e decisões estão em
[`docs/contribuicoes.md`](docs/contribuicoes.md); a coleção Postman dessas rotas é
[`docs/postman/contribuicoes.postman_collection.json`](docs/postman/contribuicoes.postman_collection.json).

**Leitura é pública; toda escrita exige login.** `POST /api/sessao` com `{"usuario", "senha"}`
devolve um token que vale 2 horas; as requisições de escrita o enviam no cabeçalho
`Authorization: Bearer <token>`. Sem token, ou com token vencido ou inválido, a resposta é 401.

| Método | Rota | Resposta |
|---|---|---|
| `GET` | `/api/personagens` · `/api/eventos` (aceitam `?nome=`) | 200 + lista |
| `GET` | `/api/personagens/{id}` · `/api/eventos/{id}` | 200 ou 404 |
| `POST` | `/api/personagens` · `/api/eventos` | 201 + `Location`, 400 ou 409 |
| `PUT` | `/api/personagens/{id}` · `/api/eventos/{id}` | 200, 400 ou 404 |
| `DELETE` | `/api/personagens/{id}` · `/api/eventos/{id}` | 204 ou 404 (participações saem junto) |
| `GET` | `/api/personagens/{id}/eventos` · `/api/eventos/{id}/participantes` | 200 + lista, ou 404 |
| `GET` | `/api/personagens/{id}/eventos/{eventoId}` (um vínculo) | 200 ou 404 |
| `PUT` | `/api/personagens/{id}/eventos/{eventoId}` (vincula; corpo `{"descricao"}` opcional) | 201 ou 200, 400, 404 |
| `DELETE` | `/api/personagens/{id}/eventos/{eventoId}` (desvincula) | 204 ou 404 |
| `POST` | `/api/sessao` (login do curador; corpo `{"usuario", "senha"}`) | 200 + token, 400 ou 401 |
| `GET` · `POST` · `PUT` · `DELETE` | `/api/locais` · `/api/locais/{id}` (mesmo contrato de eventos) | como acima |
| `GET` | `/api/relacoes/tipos` (catálogo: tipo e par de espécies permitido) | 200 + lista |
| `GET` | `/api/relacoes` (aceita `?entidade={id}`) | 200 + lista, ou 404 |
| `PUT` | `/api/relacoes` (corpo `{"origem", "tipo", "destino", "descricao"}`) | 201 ou 200, 400, 404 |
| `DELETE` | `/api/relacoes?origem=&tipo=&destino=` | 204 ou 404 |
| `GET` | `/api/grafo` (todos os nós e arestas) | 200 |

Todas as escritas (`POST`, `PUT`, `DELETE`, exceto o login) exigem o token do curador.

### Interface em React (Etapa 08)

A interface final fica em `cliente/`: React 19 + Vite + React Router + vis-network, consumindo a
API acima. Com o banco e a API ligados (seção anterior), em outro terminal:

```bash
cd cliente
npm install
npm run dev
```

Depois, abra **http://localhost:5173**. O Vite repassa tudo o que começa com `/api` para a porta
8080, então a API não precisa liberar CORS. Qualquer pessoa consulta; para cadastrar, editar,
excluir e criar relações, clique em **Entrar** no cabeçalho e use o usuário e a senha de
`api/config/local.properties`.

| Tela | O que experimentar |
|---|---|
| `/` | apresentação, números do acervo e atalhos |
| `/grafo` | o acervo inteiro como rede; filtro por espécie; clique num nó ou numa aresta |
| `/personagens` · `/eventos` · `/locais` | lista com busca; ficha com todas as conexões; criar, editar e excluir (curador) |
| `/painel` | números, tabela de entidades com busca e filtro; editar e excluir (curador) |
| `/relacoes/nova` | criar uma relação com os tipos que o catálogo permite (curador) |

Os testes (194, Vitest + Testing Library) rodam com `npm test` dentro de `cliente/`. Como os
componentes e o estado estão organizados está em [`docs/etapa-08.md`](docs/etapa-08.md).

### Front-end das Etapas 02 a 05 (registro)

O site anterior continua no repositório, com o servidor simulado (json-server) da Etapa 05. Ele
não usa a API; a interface que usa é o cliente React acima. É preciso ter o **Node.js** instalado:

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
| [`docs/etapa-06.md`](docs/etapa-06.md) | **Etapa 06 — API REST da aplicação.** Arquitetura, endpoints, validações, códigos HTTP, formato único de erro, exemplos reais de requisição e resposta, instruções de execução, coleção Postman e 33 testes automatizados. |
| [`docs/etapa-07.md`](docs/etapa-07.md) | **Etapa 07 — Persistência e CRUD com banco de dados.** Escolha do Neo4j, modelo do banco, entidades `Personagem` e `Evento`, relação `PARTICIPOU_DA`, criação do banco, separação entre API e banco, erros de persistência (409/503), exemplos CRUD com o Cypher equivalente, persistência entre reinicializações e 59 testes automatizados. |
| [`docs/etapa-08.md`](docs/etapa-08.md) | **Etapa 08 — Aplicação com framework front-end.** O sistema completo em React: como o React organiza componentes (árvore, reutilização, comunicação) e estado (local, hooks próprios, Context + `useReducer`, URL), login do curador, grafo de conexões, consumo da API, carregamento e erros, formulários, atualização após o CRUD, as jornadas completas, 194 testes e 19 capturas. |
| [`docs/contribuicoes.md`](docs/contribuicoes.md) | **Contribuições e confiança (depois da Etapa 08).** Contas abertas com confiança conquistada (novato → confiável → curador), fila de revisão, fonte e autor em tudo, histórico com desfazer por pessoa e a IA auditora que confere cada proposta no Wikidata — com o porquê de cada escolha, as rotas novas, os testes, 11 capturas e as melhorias futuras. |

---

## Estrutura do repositório

```
historia-em-grafos/
├── README.md                          → este arquivo
├── package.json                       → comandos npm start e npm run restaurar (front + json-server)
├── docker-compose.yml                 → banco Neo4j da API (Etapa 06)
├── cliente/                           → interface final — React 19 · Vite · React Router · vis-network (Etapa 08)
│   ├── package.json, vite.config.js   → comandos npm run dev / build / test e proxy /api → 8080
│   └── src/
│       ├── api/                       → único lugar que chama a API (fetch, token e tratamento de erros)
│       ├── hooks/                     → estado reutilizável: useRecurso, useEnvio, useFormulario
│       ├── contexto/                  → estado compartilhado: avisos e sessão do curador (Context + useReducer)
│       ├── dominio/                   → regras puras: rotas das entidades, contagens, conexões, catálogo
│       ├── grafo/                     → conversão do grafo da API para os nós e arestas da vis-network
│       ├── componentes/               → peças reutilizáveis: formulários, conexões, grafo, login…
│       ├── paginas/                   → telas: início, grafo, listas, fichas, edição, painel, nova relação
│       ├── validacao/                 → regras dos formulários (as mesmas da API)
│       └── estilo.css                 → o CSS da Etapa 03, adaptado ao React
├── api/                               → API REST — Spring Boot 4 · Java 21 · Neo4j (Etapa 06)
│   ├── pom.xml, mvnw, mvnw.cmd        → build Maven e Maven Wrapper
│   └── src/
│       ├── main/java/br/historiaemgrafos/api/
│       │   ├── personagem/            → controlador, serviço, validação, repositório, entidade e DTOs
│       │   ├── evento/                → o mesmo para eventos (Etapa 07)
│       │   ├── participacao/          → relação PARTICIPOU_DA: rotas, regras e o Cypher da aresta
│       │   ├── local/                 → o mesmo para locais (Etapa 08)
│       │   ├── relacao/               → catálogo de tipos e as relações gerais entre entidades
│       │   ├── grafo/                 → GET /api/grafo: todos os nós e arestas
│       │   ├── seguranca/             → login do curador, token JWT e proteção das escritas
│       │   ├── validacao/             → validação comum (um erro por campo, na ordem dos campos)
│       │   ├── erro/                  → tratamento único de erros (application/problem+json)
│       │   └── carga/                 → restrições do banco e carga do acervo de exemplo
│       └── test/                      → 112 testes (MockMvc + Testcontainers)
├── servidor/
│   └── acervo-inicial.json            → acervo de exemplo (json-server e carga inicial da API)
├── docs/
│   ├── proposta.md                    → proposta do projeto (Etapa 01)
│   ├── etapa-02.md                    → documentação do protótipo (Etapa 02)
│   ├── etapa-03.md                    → documentação da responsividade (Etapa 03)
│   ├── etapa-04.md                    → documentação da interatividade (Etapa 04)
│   ├── etapa-05.md                    → documentação da comunicação assíncrona (Etapa 05)
│   ├── etapa-06.md                    → documentação da API REST (Etapa 06)
│   ├── etapa-07.md                    → documentação da persistência e do banco (Etapa 07)
│   ├── etapa-08.md                    → documentação do sistema completo em React (Etapa 08)
│   ├── contribuicoes.md               → contribuições, confiança e IA auditora (depois da Etapa 08)
│   ├── banco/
│   │   └── esquema.cypher             → restrições do banco (a API também as cria ao subir)
│   ├── postman/                       → coleções Postman da API (acervo e contribuições)
│   └── evidencias/
│       ├── etapa-03/                  → 9 capturas: 3 telas x 3 viewports
│       ├── etapa-04/                  → 14 capturas das funcionalidades interativas
│       ├── etapa-05/                  → 13 capturas de consulta, envio, carregamento e erro
│       ├── etapa-06/                  → capturas da API, relatório do newman e consulta ao Neo4j
│       ├── etapa-07/                  → capturas, newman, persistência após reinício e modelo do banco
│       ├── etapa-08/                  → 19 capturas do sistema contra a API real e a saída dos testes
│       └── contribuicoes/             → 11 capturas da fila e da confiança, newman e saída dos testes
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
| **06** | API REST da aplicação | `etapa-06` | ✅ Entregue |
| **07** | Persistência e CRUD com banco de dados | `etapa-07` | ✅ Entregue |
| **08** | Aplicação com framework front-end | `etapa-08` | ✅ Entregue |

---

## Status do projeto

O repositório deixou a fase de prototipação: além da interface, já tem o **servidor da
aplicação**. A Etapa 01 entregou a
definição do problema e a especificação funcional; a Etapa 02 entregou a primeira interface
Web, construída com HTML semântico e sem comportamento dinâmico; a Etapa 03 torna essa
interface responsiva — mesma estrutura HTML, adaptada de 1440px a 390px apenas com CSS; a
Etapa 04 acrescenta comportamento com JavaScript: busca, validação, inclusão e remoção sobre
dados mantidos no navegador; a Etapa 05 organiza o código em módulos e passa a buscar e enviar os
dados de forma assíncrona a um servidor simulado, tratando carregamento, sucesso e erro; a Etapa 06
implementa a API REST real — Spring Boot 4 e Neo4j, como previsto na *Stack pretendida* — com o
recurso `personagens` completo (consulta, criação, alteração e exclusão), validação de entrada e
erros padronizados; a Etapa 07 documenta o banco e amplia a persistência com a entidade `Evento` e
a relação `PARTICIPOU_DA` entre personagens e eventos, com restrições de unicidade e tratamento de
erros de persistência; a Etapa 08 completa a API (locais, todas as relações do catálogo, o grafo
inteiro e o login do curador) e entrega a interface final em React, com todas as telas da proposta:
início, grafo de conexões, listas e fichas de personagens, eventos e locais, painel do curador e
cadastro de relações.
