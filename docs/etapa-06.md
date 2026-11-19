# ETAPA 06 — API REST da Aplicação

**Aplicação:** História em Grafos
**Aluno:** Enzo Simon
**Disciplina:** Tecnologia de Construção de Software 1
**Professor:** Jaderson
**Data:** 18/11/2026

---

## Sumário da entrega

| Exigência do enunciado | Onde é atendida |
|---|---|
| API com pelo menos um recurso principal | item 3 — recurso **`personagens`** |
| GET para consulta | item 4 — `GET /api/personagens` (com filtro opcional `?nome=`) |
| GET para consulta individual | item 4 — `GET /api/personagens/{id}` |
| POST para criação | item 4 — `POST /api/personagens` |
| PUT ou PATCH para alteração | item 4 — `PUT /api/personagens/{id}` |
| DELETE para exclusão | item 4 — `DELETE /api/personagens/{id}` |
| 1. Utilizar HTTP adequadamente | itens 4 e 5 — método com a semântica certa, `Location` no 201, 204 sem corpo, `Allow` no 405 |
| 2. Utilizar JSON | item 3 — entrada e saída em `application/json`; erros em `application/problem+json` |
| 3. Códigos HTTP coerentes | item 5 — 200, 201, 204, 400, 404, 405, 415, 500 e 503 |
| 4. Validar entradas | item 5.1 |
| 5. Informar erros de maneira consistente | item 6 — um único formato para todo erro |
| 6. Organizar as rotas | itens 2 e 4 — prefixo `/api`, recurso no plural, id no caminho, um controlador por recurso |
| 7. Permitir testes com Postman, Insomnia ou curl | itens 7 e 9 — coleção Postman e exemplos `curl` |
| **Entrega:** código da API | pasta **`api/`** e `docker-compose.yml` |
| **Entrega:** documentação dos endpoints | item 4 |
| **Entrega:** exemplos de requisições | item 7 |
| **Entrega:** exemplos de respostas | item 7 — respostas reais, capturadas da API rodando |
| **Entrega:** coleção Postman, Insomnia ou equivalente | **`docs/postman/historia-em-grafos.postman_collection.json`** |
| **Entrega:** instruções para execução | item 8 |

Foi mantido o padrão das etapas anteriores: tag **`etapa-06`**, documento **`/docs/etapa-06.md`** e
evidências em **`/docs/evidencias/etapa-06/`**.

Até a Etapa 05 o "servidor" era o json-server, um simulador que gera rotas a partir de um arquivo
JSON, sem validação nem tratamento de erro próprio. Nesta etapa a aplicação ganha o **servidor de
verdade**, com as tecnologias declaradas na proposta (Etapa 01, itens 10 e 11): **Java 21,
Spring Boot 4, Spring Web MVC, Spring Data Neo4j, Maven e Neo4j**.

---

## 1. Escopo da etapa

O enunciado pede **pelo menos um recurso principal**. O recurso escolhido é **`personagens`**, a
entidade central da proposta — é ela que dá nome à listagem, ao cadastro e ao painel construídos
nas etapas anteriores. Ele tem o ciclo completo: consulta, consulta individual, criação, alteração
e exclusão, com validação e erros padronizados.

Ficam para as etapas seguintes, conforme o desenvolvimento incremental:

- os recursos **eventos**, **locais** e **relações** na API;
- o **front-end consumindo a API** — as telas das Etapas 02 a 05 continuam iguais, sobre o
  json-server (`npm start`, porta 3000). A API roda ao lado, na porta 8080, e é testada pelo
  Postman, pelo `curl` e pelos testes automatizados;
- a **autenticação** do curador (Spring Security e JWT).

---

## 2. Arquitetura

```
historia-em-grafos/
├── docker-compose.yml                         → Neo4j 5 em contêiner (portas 7474 e 7687)
└── api/                                       → projeto Maven da API
    ├── pom.xml                                → Spring Boot 4.0.9 · Java 21
    ├── mvnw / mvnw.cmd                        → Maven Wrapper: não é preciso instalar o Maven
    └── src/
        ├── main/java/br/historiaemgrafos/api/
        │   ├── ApiApplication.java            → ponto de entrada
        │   ├── personagem/
        │   │   ├── PersonagemController.java  → rotas HTTP
        │   │   ├── PersonagemService.java     → regras: geração de id, busca, alteração, exclusão
        │   │   ├── ValidadorPersonagem.java   → validação da entrada
        │   │   ├── PersonagemRepository.java  → acesso ao Neo4j (Spring Data Neo4j + Cypher)
        │   │   ├── Personagem.java            → nó :Personagem do grafo
        │   │   ├── PersonagemEntrada.java     → DTO do corpo recebido (POST e PUT)
        │   │   └── PersonagemResposta.java    → DTO do corpo devolvido
        │   ├── erro/
        │   │   ├── TratadorDeErros.java       → transforma toda falha em application/problem+json
        │   │   ├── BancoIndisponivel.java     → reconhece o Neo4j fora do ar (vira 503)
        │   │   ├── RecursoNaoEncontradoException.java, DadosInvalidosException.java, ErroDeCampo.java
        │   └── carga/
        │       └── CargaInicial.java          → cria a restrição de id único e carrega o acervo de exemplo
        ├── main/resources/application.properties
        └── test/java/...                      → 33 testes automatizados (item 9.2)
```

As camadas são as descritas na proposta (item 10): **controlador → serviço → repositório →
domínio**, com **DTOs** entre o domínio e o HTTP. O controlador só traduz HTTP; as regras ficam no
serviço; só o repositório conhece o banco.

```mermaid
flowchart LR
    C["Cliente<br/>Postman · curl · navegador"] -->|"HTTP + JSON"| CTRL["PersonagemController<br/>/api/personagens"]
    CTRL --> SVC["PersonagemService<br/>+ ValidadorPersonagem"]
    SVC --> REPO["PersonagemRepository<br/>Spring Data Neo4j"]
    REPO -->|"Cypher · Bolt 7687"| DB[("Neo4j 5<br/>nós :Personagem")]
    CTRL -. "exceções" .-> ERR["TratadorDeErros<br/>application/problem+json"]
    ERR -. "erro padronizado" .-> C
```

**Decisões:**

- **Neo4j já nesta etapa.** A proposta define um banco de grafos; usar memória agora e trocar
  depois seria fazer o servidor duas vezes. O banco roda em Docker (`docker compose up -d --wait`),
  sem instalação. O `docker-compose.yml` tem um *healthcheck*: com `--wait`, o comando só termina
  quando o banco já aceita consultas, e a API nunca sobe antes dele.
- **O id é gerado pela API**, no mesmo formato que o front usa desde a Etapa 04 (`PER-0007`):
  maior número já usado + 1. Um `id` enviado no corpo é ignorado — o cliente não escolhe o
  identificador. Uma **restrição de unicidade** no Neo4j (`CargaInicial.java:49`) impede que o
  banco guarde dois nós com o mesmo id. A regra "maior + 1" supõe um curador cadastrando por vez,
  que é o uso previsto na proposta; cadastros simultâneos ficam para quando houver autenticação.
- **Carga inicial.** Se o banco estiver vazio ao subir, a API grava os 6 personagens de
  `servidor/acervo-inicial.json` — o mesmo acervo de exemplo da Etapa 05. O arquivo é encontrado
  com a API iniciada tanto da raiz do repositório quanto de dentro de `api/`; se não for
  encontrado, a API sobe mesmo assim, com um aviso no log.
- **Configuração fora do código.** Endereço, usuário e senha do banco vêm de variáveis de ambiente
  (`NEO4J_URI`, `NEO4J_USERNAME`, `NEO4J_PASSWORD`); os valores padrão batem com o
  `docker-compose.yml`, para rodar sem configurar nada.

---

## 3. O recurso `personagens`

Representação JSON de um personagem:

```json
{
  "id": "PER-0002",
  "nome": "Henrique VIII",
  "dinastia": "Casa Tudor",
  "nascimento": 1491,
  "morte": 1547,
  "regiao": "Inglaterra"
}
```

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `id` | texto `PER-NNNN` | — | gerado pela API; ignorado se vier no corpo |
| `nome` | texto | **sim** | 2 a 120 caracteres, depois de retirar os espaços das pontas |
| `dinastia` | texto | não | até 80 caracteres |
| `nascimento` | número inteiro | não | entre −3000 e o ano atual (negativo = antes de Cristo) |
| `morte` | número inteiro | não | mesma faixa; não pode ser anterior ao `nascimento` |
| `regiao` | texto | não | até 80 caracteres |

Os nomes dos campos são os mesmos usados pelo front e pelo acervo desde a Etapa 04. Campo opcional
ausente ou em branco é gravado como `null` e aparece como `null` na resposta — o formato do objeto
é sempre o mesmo.

---

## 4. Endpoints

URL base: **`http://localhost:8080`**

| Método | Rota | O que faz | Sucesso | Erros possíveis |
|---|---|---|---|---|
| `GET` | `/api/personagens` | lista todos, em ordem alfabética | **200** + lista | 503 |
| `GET` | `/api/personagens?nome={termo}` | lista os que têm o termo no nome (sem diferenciar maiúsculas) | **200** + lista (pode ser vazia) | 503 |
| `GET` | `/api/personagens/{id}` | consulta um personagem | **200** + objeto | 404, 503 |
| `POST` | `/api/personagens` | cria um personagem | **201** + objeto criado + cabeçalho `Location` | 400, 415, 503 |
| `PUT` | `/api/personagens/{id}` | altera um personagem (substituição completa) | **200** + objeto alterado | 400, 404, 415, 503 |
| `DELETE` | `/api/personagens/{id}` | exclui um personagem | **204** sem corpo | 404, 503 |

- **POST e PUT** exigem `Content-Type: application/json`.
- **PUT substitui o recurso inteiro:** campo que não vier no corpo passa a ser `null`. O id é sempre
  o da URL, mesmo que o corpo traga outro. O enunciado aceita PUT **ou** PATCH; foi escolhido o PUT.
- **Rotas organizadas:** tudo sob `/api`, recurso no plural, identificador no caminho, filtro na
  query string, e um controlador (`PersonagemController.java`) para o recurso.

---

## 5. Validações e códigos HTTP

### 5.1 Validação da entrada

| Situação | Resposta |
|---|---|
| `nome` ausente, vazio ou só com espaços | 400 — `nome`: "é obrigatório" |
| `nome` com 1 ou mais de 120 caracteres | 400 — `nome`: "deve ter entre 2 e 120 caracteres" |
| `dinastia` ou `regiao` com mais de 80 caracteres | 400 — "deve ter no máximo 80 caracteres" |
| `nascimento` ou `morte` fora de −3000 até o ano atual | 400 — "deve estar entre -3000 e 2026" |
| `morte` anterior ao `nascimento` | 400 — `morte`: "não pode ser anterior ao nascimento" |
| JSON malformado, ou texto não numérico ou número decimal num campo de ano (`"abc"`, `1491.5`) | 400 — "Corpo da requisição inválido" |
| `Content-Type` diferente de JSON | 415 |

Os textos recebidos são aparados (espaços das pontas removidos) antes da validação.
**Todos os campos inválidos são informados de uma vez**, cada um com seu motivo — o cliente não
precisa corrigir um erro para descobrir o próximo. Um ano decimal é **recusado**, não arredondado
(`application.properties:14`).

### 5.2 Códigos HTTP usados

| Código | Quando |
|---|---|
| **200 OK** | consulta e alteração bem-sucedidas |
| **201 Created** | criação; o cabeçalho `Location` aponta para o novo recurso |
| **204 No Content** | exclusão bem-sucedida (sem corpo) |
| **400 Bad Request** | dados inválidos ou corpo ilegível |
| **404 Not Found** | id inexistente, ou rota que não existe |
| **405 Method Not Allowed** | método não aceito na rota (ex.: `DELETE /api/personagens`); o cabeçalho `Allow` lista os aceitos |
| **415 Unsupported Media Type** | corpo enviado sem ser JSON |
| **503 Service Unavailable** | o Neo4j está fora do ar — problema temporário, não do cliente |
| **500 Internal Server Error** | qualquer falha inesperada; a resposta não expõe detalhes internos |

---

## 6. Formato único de erro

Todo erro, de qualquer rota e de qualquer tipo, é respondido no mesmo formato: o padrão
**Problem Details for HTTP APIs (RFC 9457)**, com `Content-Type: application/problem+json`.
O Spring tem suporte nativo a ele (`ProblemDetail`); a classe `TratadorDeErros.java` concentra
todas as respostas de erro e escreve as mensagens em português.

| Campo | Significado |
|---|---|
| `status` | o código HTTP, repetido no corpo |
| `title` | o tipo do problema, sempre o mesmo texto para o mesmo tipo ("Dados inválidos", "Recurso não encontrado"…) |
| `detail` | a explicação deste caso específico |
| `instance` | a rota que gerou o erro |
| `erros` | só em erro de validação: lista de `{ "campo", "mensagem" }` |

Exemplo — dois campos inválidos na mesma requisição:

```json
{
  "detail": "A requisição tem 2 campo(s) inválido(s).",
  "instance": "/api/personagens",
  "status": 400,
  "title": "Dados inválidos",
  "erros": [
    { "campo": "nome", "mensagem": "é obrigatório" },
    { "campo": "morte", "mensagem": "não pode ser anterior ao nascimento" }
  ]
}
```

Pela RFC 9457, a ausência do campo `type` equivale a `"about:blank"`: o problema é descrito pelo
próprio código HTTP e pelo `title`. Por isso o Spring o omite.

---

## 7. Exemplos de requisições e respostas

Todas as respostas abaixo foram **capturadas da API rodando**, com o acervo de exemplo. Os comandos
usam o `curl`; no PowerShell do Windows, escreva `curl.exe` (no PowerShell, `curl` sozinho é outro
comando). Dos cabeçalhos de resposta, só os relevantes foram mantidos.

### 7.1 Listar personagens — `GET /api/personagens`

```bash
curl -i http://localhost:8080/api/personagens
```

```http
HTTP/1.1 200
Content-Type: application/json

[{"id":"PER-0005","nome":"Eduardo IV","dinastia":"Casa Plantageneta","nascimento":1442,"morte":1483,"regiao":null},{"id":"PER-0003","nome":"Elizabeth I","dinastia":"Casa Tudor","nascimento":1533,"morte":1603,"regiao":"Inglaterra"},{"id":"PER-0001","nome":"Henrique VII","dinastia":"Casa Tudor","nascimento":1457,"morte":1509,"regiao":"Inglaterra"},{"id":"PER-0002","nome":"Henrique VIII","dinastia":"Casa Tudor","nascimento":1491,"morte":1547,"regiao":"Inglaterra"},{"id":"PER-0006","nome":"Maria, Rainha dos Escoceses","dinastia":"Casa Stuart","nascimento":1542,"morte":1587,"regiao":"Escócia"},{"id":"PER-0004","nome":"Ricardo III","dinastia":"Casa York","nascimento":1452,"morte":1485,"regiao":"York"}]
```

### 7.2 Filtrar por nome — `GET /api/personagens?nome=henrique`

```bash
curl -i "http://localhost:8080/api/personagens?nome=henrique"
```

```http
HTTP/1.1 200
Content-Type: application/json

[{"id":"PER-0001","nome":"Henrique VII","dinastia":"Casa Tudor","nascimento":1457,"morte":1509,"regiao":"Inglaterra"},{"id":"PER-0002","nome":"Henrique VIII","dinastia":"Casa Tudor","nascimento":1491,"morte":1547,"regiao":"Inglaterra"}]
```

Sem resultado, a resposta é `200` com a lista vazia `[]` — buscar e não achar não é erro.

### 7.3 Consultar um personagem — `GET /api/personagens/{id}`

```bash
curl -i http://localhost:8080/api/personagens/PER-0002
```

```http
HTTP/1.1 200
Content-Type: application/json

{"id":"PER-0002","nome":"Henrique VIII","dinastia":"Casa Tudor","nascimento":1491,"morte":1547,"regiao":"Inglaterra"}
```

**Id inexistente:**

```bash
curl -i http://localhost:8080/api/personagens/PER-9999
```

```http
HTTP/1.1 404
Content-Type: application/problem+json

{"detail":"Não existe personagem com id PER-9999.","instance":"/api/personagens/PER-9999","status":404,"title":"Recurso não encontrado"}
```

### 7.4 Criar um personagem — `POST /api/personagens`

```bash
curl -i -X POST http://localhost:8080/api/personagens \
  -H "Content-Type: application/json" \
  -d '{"nome":"Jaime I","dinastia":"Casa Stuart","nascimento":1566,"morte":1625,"regiao":"Escócia"}'
```

```http
HTTP/1.1 201
Location: /api/personagens/PER-0007
Content-Type: application/json

{"id":"PER-0007","nome":"Jaime I","dinastia":"Casa Stuart","nascimento":1566,"morte":1625,"regiao":"Escócia"}
```

**Dados inválidos** — nome só com espaços e morte antes do nascimento:

```bash
curl -i -X POST http://localhost:8080/api/personagens \
  -H "Content-Type: application/json" \
  -d '{"nome":"   ","nascimento":1600,"morte":1500}'
```

```http
HTTP/1.1 400
Content-Type: application/problem+json

{"detail":"A requisição tem 2 campo(s) inválido(s).","instance":"/api/personagens","status":400,"title":"Dados inválidos","erros":[{"campo":"nome","mensagem":"é obrigatório"},{"campo":"morte","mensagem":"não pode ser anterior ao nascimento"}]}
```

**Ano fora da faixa:**

```bash
curl -i -X POST http://localhost:8080/api/personagens \
  -H "Content-Type: application/json" \
  -d '{"nome":"Sargão","nascimento":-5000}'
```

```http
HTTP/1.1 400
Content-Type: application/problem+json

{"detail":"A requisição tem 1 campo(s) inválido(s).","instance":"/api/personagens","status":400,"title":"Dados inválidos","erros":[{"campo":"nascimento","mensagem":"deve estar entre -3000 e 2026"}]}
```

**Corpo ilegível** — ano com casas decimais (o mesmo vale para JSON malformado ou texto não numérico num campo de ano):

```bash
curl -i -X POST http://localhost:8080/api/personagens \
  -H "Content-Type: application/json" \
  -d '{"nome":"Jaime I","nascimento":1491.5}'
```

```http
HTTP/1.1 400
Content-Type: application/problem+json

{"detail":"O corpo deve ser um JSON válido, com números nos campos de ano.","instance":"/api/personagens","status":400,"title":"Corpo da requisição inválido"}
```

**Corpo que não é JSON:**

```bash
curl -i -X POST http://localhost:8080/api/personagens \
  -H "Content-Type: text/plain" \
  -d "Jaime I"
```

```http
HTTP/1.1 415
Accept: application/json
Content-Type: application/problem+json

{"detail":"Envie o corpo como application/json.","instance":"/api/personagens","status":415,"title":"Tipo de conteúdo não suportado"}
```

### 7.5 Alterar um personagem — `PUT /api/personagens/{id}`

```bash
curl -i -X PUT http://localhost:8080/api/personagens/PER-0007 \
  -H "Content-Type: application/json" \
  -d '{"nome":"Jaime VI e I","dinastia":"Casa Stuart","nascimento":1566,"morte":1625,"regiao":"Escócia"}'
```

```http
HTTP/1.1 200
Content-Type: application/json

{"id":"PER-0007","nome":"Jaime VI e I","dinastia":"Casa Stuart","nascimento":1566,"morte":1625,"regiao":"Escócia"}
```

**Id inexistente:**

```bash
curl -i -X PUT http://localhost:8080/api/personagens/PER-9999 \
  -H "Content-Type: application/json" \
  -d '{"nome":"Ninguém"}'
```

```http
HTTP/1.1 404
Content-Type: application/problem+json

{"detail":"Não existe personagem com id PER-9999.","instance":"/api/personagens/PER-9999","status":404,"title":"Recurso não encontrado"}
```

Dados inválidos no PUT recebem a mesma resposta 400 do POST, e o personagem não é alterado.

### 7.6 Excluir um personagem — `DELETE /api/personagens/{id}`

```bash
curl -i -X DELETE http://localhost:8080/api/personagens/PER-0007
```

```http
HTTP/1.1 204
```

**Excluir de novo** (o personagem já não existe):

```http
HTTP/1.1 404
Content-Type: application/problem+json

{"detail":"Não existe personagem com id PER-0007.","instance":"/api/personagens/PER-0007","status":404,"title":"Recurso não encontrado"}
```

### 7.7 Outros erros

**Método não aceito na rota:**

```bash
curl -i -X DELETE http://localhost:8080/api/personagens
```

```http
HTTP/1.1 405
Allow: POST, GET
Content-Type: application/problem+json

{"detail":"O método DELETE não é aceito em /api/personagens.","instance":"/api/personagens","status":405,"title":"Método não permitido"}
```

**Rota inexistente:**

```bash
curl -i http://localhost:8080/api/inexistente
```

```http
HTTP/1.1 404
Content-Type: application/problem+json

{"detail":"Não existe a rota /api/inexistente.","instance":"/api/inexistente","status":404,"title":"Rota não encontrada"}
```

**Banco de dados fora do ar** (Neo4j parado com `docker compose stop neo4j`):

```bash
curl -i http://localhost:8080/api/personagens
```

```http
HTTP/1.1 503
Content-Type: application/problem+json

{"detail":"O banco de dados não está acessível no momento. Tente novamente.","instance":"/api/personagens","status":503,"title":"Serviço indisponível"}
```

A API **continua no ar** sem o banco — inclusive se for iniciada com ele desligado — e volta a
responder normalmente assim que o Neo4j é religado, sem precisar ser reiniciada. Só a carga
inicial e a criação da restrição de unicidade acontecem na subida: se a API foi iniciada com o
banco desligado e ele estava vazio, reinicie a API depois de ligar o banco para que o acervo de
exemplo seja carregado (o log avisa).

---

## 8. Como executar

### 8.1 Pré-requisitos

- **Docker Desktop** ligado (para o Neo4j);
- **JDK 21**, com a variável `JAVA_HOME` apontando para ele — o `mvnw` usa o Java do `JAVA_HOME`,
  não o do `PATH`. Não é preciso instalar o Maven: o projeto traz o Maven Wrapper (`mvnw`).

```powershell
# Windows (PowerShell), se o JAVA_HOME apontar para outra versão — ajuste o caminho do seu JDK 21:
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
```

### 8.2 Subir o banco e a API

Na raiz do repositório:

```bash
git checkout etapa-06
docker compose up -d --wait   # liga o Neo4j e espera ele ficar pronto
cd api
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

A API fica em **http://localhost:8080/api/personagens**. Na primeira execução o Maven baixa as
dependências, o que leva alguns minutos. Para parar a API, `Ctrl+C`; para desligar o banco,
`docker compose stop`.

O painel do Neo4j fica em **http://localhost:7474** (usuário `neo4j`, senha `historia-em-grafos`).
A consulta `MATCH (p:Personagem) RETURN p` mostra os nós gravados pela API.

### 8.3 Voltar ao acervo de exemplo

Pare a API (`Ctrl+C`) e, na raiz do repositório:

```bash
docker compose down -v        # desliga o banco e apaga os dados
docker compose up -d --wait   # liga um banco vazio
cd api
./mvnw spring-boot:run        # a API encontra o banco vazio e recarrega os 6 personagens
```

A carga inicial só acontece quando a API sobe; por isso ela precisa ser reiniciada.

### 8.4 Front-end

As telas das etapas anteriores continuam funcionando como na Etapa 05, sobre o json-server:
`npm install` e `npm start` na raiz, e **http://localhost:3000**. Front e API podem ficar ligados
ao mesmo tempo, porque usam portas diferentes.

---

## 9. Como testar

### 9.1 Postman ou newman

**Postman:** *Import* → arquivo `docs/postman/historia-em-grafos.postman_collection.json` →
*Run collection*. São **13 requisições**, em quatro pastas (Consulta, Criação, Alteração,
Exclusão), cobrindo cada operação e cada tipo de erro. Cada requisição tem testes do código HTTP e
do conteúdo da resposta (**23 verificações**). O POST guarda o id criado na variável `idCriado`,
que o PUT e o DELETE usam, de modo que a coleção deixa o acervo como estava. A variável `baseUrl`
vale `http://localhost:8080`.

**Pela linha de comando**, sem instalar o Postman (é preciso o Node.js):

```bash
npx newman run docs/postman/historia-em-grafos.postman_collection.json
```

Resultado obtido: **13 requisições, 23 verificações, 0 falhas** (`docs/evidencias/etapa-06/newman.txt`).

### 9.2 Testes automatizados

```bash
cd api
./mvnw test                   # Windows: .\mvnw.cmd test
```

São **33 testes** (JUnit 5 + MockMvc). Os de integração sobem a aplicação inteira contra um
**Neo4j real**, criado pelo **Testcontainers** num contêiner descartável — por isso precisam do
Docker ligado, mas não do banco do `docker-compose.yml`, que não é tocado.

| Classe | O que verifica |
|---|---|
| `ConsultaPersonagemTest` (7) | lista ordenada, filtro sem diferenciar maiúsculas, filtro sem resultado, consulta por id, 404 de id e de rota, carga inicial que não duplica |
| `CriacaoPersonagemTest` (10) | 201 + `Location`, id do corpo ignorado, id não reaproveita o número de um removido do meio da sequência, aparar espaços, dois erros de uma vez, ano fora da faixa, ano decimal, ano texto, JSON malformado, 415 |
| `AlteracaoExclusaoPersonagemTest` (7) | PUT completo, PUT que substitui tudo e ignora o id do corpo, PUT 404, PUT 400 sem alterar, DELETE 204, DELETE 404, 405 com `Allow` |
| `TratadorDeErrosTest` (4) | banco fora do ar vira 503 (direto e embrulhado pelo Spring Data), erro inesperado vira 500 sem vazar detalhes |
| `CargaInicialTest` (4) | a API sobe com o banco desligado; outras falhas na subida continuam aparecendo; o acervo é encontrado com a API iniciada de dentro de `api/`; acervo inexistente não derruba a subida |
| `ApiApplicationTest` (1) | a aplicação sobe |

Resultado: **33 testes, 0 falhas**.

---

## 10. Matriz de evidências

| Requisito | Arquivo(s) | Evidência |
|---|---|---|
| **GET consulta** | `PersonagemController.java` | `@GetMapping` em `:29`; capturas `01`, `02`; item 7.1–7.2 |
| **GET individual** | `PersonagemController.java` | `@GetMapping("/{id}")` em `:34`; capturas `03`, `04`; item 7.3 |
| **POST** | `PersonagemController.java`, `PersonagemService.java` | `@PostMapping` em `:40`, `201` + `Location` em `:43`; id em `PersonagemService.java:36`; item 7.4 |
| **PUT** | `PersonagemController.java` | `@PutMapping` em `:46`; item 7.5 |
| **DELETE** | `PersonagemController.java` | `@DeleteMapping` em `:52`, `204` em `:55`; item 7.6 |
| **HTTP adequado** | `PersonagemController.java`, `TratadorDeErros.java` | `consumes = application/json` em `:40` e `:46`; `Allow` no 405 (`TratadorDeErros.java:68`); item 7 |
| **JSON** | DTOs `PersonagemEntrada`, `PersonagemResposta` | respostas `application/json` e `application/problem+json`; item 7 |
| **Códigos HTTP coerentes** | `PersonagemController.java`, `TratadorDeErros.java` | tabela do item 5.2; `newman.txt` |
| **Validar entradas** | `PersonagemEntrada.java`, `ValidadorPersonagem.java` | anotações em `PersonagemEntrada.java:12-23`; `validar()` em `ValidadorPersonagem.java:34`; `application.properties:14` |
| **Erros consistentes** | `TratadorDeErros.java` | handlers em `:33`, `:38`, `:46`, `:57`, `:68`, `:75`, `:82`, `:89`; montagem única do corpo em `:101-105`; item 6 |
| **Rotas organizadas** | `PersonagemController.java` | `@RequestMapping("/api/personagens")` em `:20`; item 4 |
| **Testável por Postman/curl** | `docs/postman/` | coleção com 13 requisições; `newman.txt`; captura `05`; item 7 |
| **Persistência em Neo4j** | `Personagem.java`, `PersonagemRepository.java`, `docker-compose.yml` | `neo4j-personagens.txt` (consulta Cypher direto no banco) |

---

## 11. Evidências

Diretório: **`/docs/evidencias/etapa-06/`**. As capturas `01` a `04` são do navegador (Microsoft
Edge) abrindo as rotas `GET` da API em 1280 × 800; a `05` é o relatório gerado pelo newman.

| Arquivo | O que demonstra |
|---|---|
| `01-get-lista.png` | `GET /api/personagens` — os 6 personagens vindos do Neo4j, em ordem alfabética |
| `02-get-filtro-nome.png` | `GET /api/personagens?nome=henrique` — filtro por nome |
| `03-get-por-id.png` | `GET /api/personagens/PER-0002` — consulta individual |
| `04-get-404-padronizado.png` | `GET /api/personagens/PER-9999` — erro 404 no formato padronizado |
| `05-relatorio-newman.png` | coleção Postman executada: 13 requisições, 23 verificações, 0 falhas |
| `relatorio-newman.html` | relatório completo do newman, com cada requisição e resposta |
| `newman.txt` | saída do newman na linha de comando |
| `neo4j-personagens.txt` | consulta `MATCH (p:Personagem)` feita direto no banco: os dados estão no Neo4j |

---

## 12. O que fica para as próximas etapas

- Recursos **eventos**, **locais** e **relações** na API, com as relações gravadas como arestas
  do grafo (proposta, item 11).
- **Front-end consumindo a API** no lugar do json-server — só `web/assets/js/api.js` precisa
  mudar, porque é o único arquivo que conhece a comunicação.
- **Autenticação** do curador com Spring Security e JWT, protegendo as operações de escrita.
- **Edição** pelo front: a operação já existe na API (`PUT`), falta a tela.
