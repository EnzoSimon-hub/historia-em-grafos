# ETAPA 07 — Persistência e CRUD com Banco de Dados

**Aplicação:** História em Grafos
**Aluno:** Enzo Simon
**Disciplina:** Tecnologia de Construção de Software 1
**Professor:** Jaderson
**Data:** 26/11/2026

---

## Sumário da entrega

| Exigência do enunciado | Onde é atendida |
|---|---|
| 1. Utilizar um banco de dados | itens 2 e 6 — **Neo4j 5**, banco de grafos, em contêiner Docker com volume persistente |
| 2. Pelo menos duas entidades relacionadas | itens 3, 4 e 5 — **`Personagem`** e **`Evento`**, ligados pela relação **`PARTICIPOU_DA`** |
| 3. Criação, consulta, atualização e exclusão | itens 8 e 10 — CRUD completo de personagens e eventos, e da própria relação |
| 4. Persistir os dados entre reinicializações | item 11 — dado criado, API e banco reiniciados, dado lido de volta |
| 5. Implementar validações | item 9.1 |
| 6. Tratar erros de persistência | item 9.2 — **409** (restrição violada), **503** (banco fora do ar), **404**, exclusão em cascata |
| 7. Evitar acoplamento desnecessário entre API e banco | item 7 |
| O banco pode ser relacional ou NoSQL; **explicar a escolha** | item 2 |
| **Entrega:** modelo do banco | item 3 |
| **Entrega:** descrição das entidades | item 4 |
| **Entrega:** descrição dos relacionamentos | item 5 |
| **Entrega:** instruções para criação do banco | item 6 e o script **`docs/banco/esquema.cypher`** |
| **Entrega:** exemplos de operações CRUD | item 10 — requisições e respostas reais, e o Cypher equivalente |

Foi mantido o padrão das etapas anteriores: tag **`etapa-07`**, documento **`/docs/etapa-07.md`** e
evidências em **`/docs/evidencias/etapa-07/`**. A coleção Postman da Etapa 06 foi ampliada com as
rotas novas.

---

## 1. Escopo da etapa

O objetivo do enunciado é "substituir os dados temporários da API por persistência real". Neste
projeto **não havia dados temporários a substituir**: a API da Etapa 06 já nasceu gravando no
Neo4j, que era o banco previsto na proposta (Etapa 01). O que faltava para cumprir esta etapa era:

- **uma segunda entidade relacionada** — a API só tinha `personagens`;
- **o relacionamento** entre elas, com operações próprias;
- **erros de persistência além do banco fora do ar** — em especial, um id repetido sobrescrevia o
  registro existente em silêncio (pendência registrada na Etapa 06);
- **a documentação do banco**: modelo, entidades, relacionamento, criação e a justificativa da escolha.

**Entrou:** a entidade `Evento` com CRUD completo; a relação `Personagem —PARTICIPOU_DA→ Evento`,
que pode ser criada, consultada, alterada e desfeita; restrições de unicidade no banco com resposta
**409**; carga dos eventos e participações do acervo de exemplo.

**Ficou para as próximas etapas:** a entidade `Local`, as relações entre personagens (`PAI_DE`,
`LUTOU_CONTRA`…) e o catálogo de tipos de relação previstos na proposta; a ligação do front com a
API (as telas continuam no json-server da Etapa 05); autenticação.

---

## 2. Escolha do banco: Neo4j

O banco é o **Neo4j 5**, um banco **NoSQL orientado a grafos**: guarda **nós** (as entidades) e
**arestas** (as relações entre eles), cada um com suas propriedades. A escolha foi feita na proposta
(Etapa 01, item 11) e foi mantida porque o domínio da aplicação é, literalmente, um grafo:

1. **A relação é o centro da aplicação.** A proposta trata a relação entre personagens, eventos e
   locais como "entidade de primeira classe", com tipo, direção e descrição. No Neo4j a aresta é um
   objeto do banco e guarda suas próprias propriedades — nesta etapa, a `descricao` da participação
   (ex.: "Morreu em Bosworth, fim da guerra.") fica **na própria aresta `PARTICIPOU_DA`**.
2. **As consultas mais úteis são de vários saltos.** "Quem participou dos mesmos eventos que
   Henrique VII?" é, em Cypher, um caminho:
   `MATCH (:Personagem {id:'PER-0001'})-[:PARTICIPOU_DA]->(:Evento)<-[:PARTICIPOU_DA]-(outro) RETURN outro`.
   O banco percorre ponteiros diretos entre nós, e o custo depende do tamanho do resultado, não do
   tamanho das tabelas.
3. **O grafo é a própria visualização.** A tela de grafo do front (`grafo.html`) desenha nós e arestas; o banco
   guarda exatamente essa forma, sem conversão de tabelas para grafo.

**Por que não um banco relacional?** Daria para modelar esta etapa com três tabelas (`personagem`,
`evento` e a associativa `participacao`, com chaves estrangeiras e `ON DELETE CASCADE`). Mas cada
novo tipo de relação da proposta (`PAI_DE`, `CAUSOU`, `NASCEU_EM`, `CONTEM`…) exigiria outra
tabela associativa ou uma tabela genérica de ligações com colunas polimórficas, e as perguntas de
vários saltos ("descendentes em até 4 gerações", "a cadeia de eventos causada por esta batalha")
viram junções recursivas. O grafo absorve tipos novos de relação sem mudar o esquema.

**O que se perde** com a escolha: não há chave estrangeira nem esquema rígido de colunas — o Neo4j
aceita qualquer propriedade em qualquer nó. Por isso a **validação fica na API** (item 9.1) e as
**restrições de unicidade** são declaradas explicitamente no banco (item 6).

---

## 3. Modelo do banco

```mermaid
graph LR
    P["<b>:Personagem</b><br/>id (único)<br/>nome<br/>dinastia<br/>nascimento<br/>morte<br/>regiao"]
    E["<b>:Evento</b><br/>id (único)<br/>nome<br/>data<br/>descricao"]
    P -- ":PARTICIPOU_DA<br/>{ descricao }" --> E
```

| Elemento | Tipo no Neo4j | Propriedades | Restrição |
|---|---|---|---|
| `:Personagem` | rótulo de nó | `id`, `nome`, `dinastia`, `nascimento`, `morte`, `regiao` | `personagem_id` — `id` único |
| `:Evento` | rótulo de nó | `id`, `nome`, `data`, `descricao` | `evento_id` — `id` único |
| `:PARTICIPOU_DA` | tipo de aresta, de `:Personagem` para `:Evento` | `descricao` | no máximo uma aresta por par (garantido pela API com `MERGE`) |
| `:CargaInicial` | nó de **controle**, fora do domínio | `acervo` (`personagens` ou `eventos`), `em` (data e hora) | registra que aquela parte do acervo de exemplo já foi carregada (item 6.2) |

O acervo de exemplo carregado no banco vazio tem **6 personagens, 4 eventos e 6 participações**
(consulta real em [`neo4j-modelo.txt`](evidencias/etapa-07/neo4j-modelo.txt)):

```
(Henrique VII)  ─PARTICIPOU_DA→ (Batalha de Bosworth) ←PARTICIPOU_DA─ (Ricardo III)
(Henrique VIII) ─PARTICIPOU_DA→ (Reforma Inglesa)
(Elizabeth I)   ─PARTICIPOU_DA→ (Execução de Maria Stuart) ←PARTICIPOU_DA─ (Maria, Rainha dos Escoceses)
(Elizabeth I)   ─PARTICIPOU_DA→ (Derrota da Armada Espanhola)
```

---

## 4. Entidades

### 4.1 Personagem (nó `:Personagem`) — desde a Etapa 06

Figura histórica.

| Propriedade | Tipo | Obrigatória | Regra |
|---|---|---|---|
| `id` | texto `PER-NNNN` | — | gerado pela API (maior número + 1); único no banco |
| `nome` | texto | **sim** | 2 a 120 caracteres |
| `dinastia` | texto | não | até 80 caracteres |
| `nascimento` | inteiro | não | entre −3000 e o ano atual (negativo = a.C.) |
| `morte` | inteiro | não | mesma faixa; não pode ser anterior ao `nascimento` |
| `regiao` | texto | não | até 80 caracteres |

### 4.2 Evento (nó `:Evento`) — novo nesta etapa

Acontecimento histórico relevante (proposta, item 6.2).

| Propriedade | Tipo | Obrigatória | Regra |
|---|---|---|---|
| `id` | texto `EVE-NNNN` | — | gerado pela API (maior número + 1); único no banco |
| `nome` | texto | **sim** | 2 a 120 caracteres |
| `data` | texto | não | até 40 caracteres; **texto livre** para aceitar datas imprecisas ("1534", "c. 1204", "séc. XII"); um número enviado no JSON é guardado como texto |
| `descricao` | texto | não | até 500 caracteres |

A proposta chama a data de `dataAcontecimento`; aqui ela se chama `data` para manter o mesmo nome
usado pelo acervo de exemplo e pelo front desde a Etapa 05.

Em todo texto os espaços das pontas são retirados, e um campo opcional vazio é gravado como ausente.

---

## 5. Relacionamento: `PARTICIPOU_DA`

| Característica | Valor |
|---|---|
| Entidades | `Personagem` → `Evento` |
| Direção | do personagem para o evento ("Henrique VII **participou da** Batalha de Bosworth") |
| Cardinalidade | **N:N** — um personagem participa de vários eventos; um evento tem vários participantes |
| Propriedade | `descricao` (texto opcional, até 300 caracteres): o papel do personagem no evento |
| Unicidade | no máximo **uma** aresta por par; vincular de novo só troca a descrição |
| Exclusão de uma ponta | excluir o personagem **ou** o evento apaga as participações dele (`DETACH DELETE`); a outra ponta continua existindo |
| Desvincular | apaga só a aresta; personagem e evento continuam existindo |

A relação é um **sub-recurso do personagem** na API — `/api/personagens/{id}/eventos/{eventoId}` —
e pode ser consultada pelos dois lados (`/api/personagens/{id}/eventos` e
`/api/eventos/{id}/participantes`).

---

## 6. Criação do banco

### 6.1 Subir o banco

O banco roda em Docker, definido no [`docker-compose.yml`](../docker-compose.yml) da raiz:

```bash
docker compose up -d --wait   # baixa a imagem neo4j:5 na primeira vez, liga e espera ficar pronto
```

- Usuário `neo4j`, senha `historia-em-grafos`; painel em **http://localhost:7474**; protocolo Bolt na porta 7687.
- Os dados ficam no volume Docker **`neo4j-dados`**, que sobrevive a `docker compose restart`,
  `stop`/`start` e a reinicializações do computador.

### 6.2 Esquema e carga inicial

Não há "tabelas" a criar: rótulos e tipos de aresta passam a existir quando o primeiro nó ou aresta
é gravado. O que precisa ser declarado são as **restrições**. **A API faz isso sozinha ao subir**
([`CargaInicial.java:44`](../api/src/main/java/br/historiaemgrafos/api/carga/CargaInicial.java)):

```cypher
CREATE CONSTRAINT personagem_id IF NOT EXISTS FOR (p:Personagem) REQUIRE p.id IS UNIQUE;
CREATE CONSTRAINT evento_id     IF NOT EXISTS FOR (e:Evento)     REQUIRE e.id IS UNIQUE;
```

Em seguida, ela carrega o acervo de exemplo (`servidor/acervo-inicial.json`, o mesmo da Etapa 05)
**uma única vez por parte**: personagens, se não houver nenhum; eventos e participações, se não
houver nenhum evento. Assim, um banco criado na Etapa 06 (só com personagens) recebe os eventos na
primeira subida desta versão. No log aparece, por exemplo:
`Acervo inicial carregado: 0 personagens, 4 eventos, 6 participações.`

Depois da carga, a API grava dois nós de controle `(:CargaInicial {acervo: "personagens"})` e
`(:CargaInicial {acervo: "eventos"})`
([`MarcadorDeCarga.java`](../api/src/main/java/br/historiaemgrafos/api/carga/MarcadorDeCarga.java)).
Sem eles, apagar todos os eventos pela API e reiniciar faria a carga gravá-los de novo — a exclusão
pareceria não ter persistido. Com eles, **o que o curador apagar continua apagado** (testes
`CargaNoBancoRealTest`).

### 6.3 Criar o esquema à mão (opcional)

O script [`docs/banco/esquema.cypher`](banco/esquema.cypher) tem as mesmas instruções. Com o
contêiner ligado, na raiz do repositório (vale para PowerShell, cmd e bash):

```bash
docker cp docs/banco/esquema.cypher historia-em-grafos-neo4j:/tmp/esquema.cypher
docker exec historia-em-grafos-neo4j cypher-shell -u neo4j -p historia-em-grafos -f /tmp/esquema.cypher
```

Saída real:

```
name, labelsOrTypes, properties, type
"evento_id", ["Evento"], ["id"], "UNIQUENESS"
"personagem_id", ["Personagem"], ["id"], "UNIQUENESS"
```

Também é possível colar o script no Neo4j Browser (http://localhost:7474).

### 6.4 Apagar e recriar do zero

Pare a API, rode `docker compose down -v` (apaga o volume), depois `docker compose up -d --wait` e
ligue a API de novo: ela recria as restrições e recarrega o acervo de exemplo.

---

## 7. Separação entre API e banco

O enunciado pede para "evitar acoplamento desnecessário entre API e banco". A API é organizada em
camadas, e só a última conhece o Neo4j:

```mermaid
graph LR
    C["Controladores<br/>rotas HTTP<br/>(PersonagemController,<br/>EventoController,<br/>ParticipacaoController)"]
    S["Serviços<br/>regras e validação<br/>(PersonagemService,<br/>EventoService,<br/>ParticipacaoService)"]
    R["Repositórios<br/>único lugar com Cypher<br/>(PersonagemRepository,<br/>EventoRepository,<br/>ParticipacaoRepository)"]
    DB[("Neo4j")]
    C -- "DTOs de entrada" --> S
    S -- "DTOs de resposta" --> C
    S --> R --> DB
```

| Decisão | Por que reduz o acoplamento |
|---|---|
| **DTOs** (`EventoEntrada`, `EventoResposta`, `ParticipacaoResposta`…) entre HTTP e domínio | o JSON da API não é a classe do banco: mudar uma propriedade no Neo4j não muda o contrato da API, e o cliente não consegue gravar campos que não deveria (como o `id`) |
| **Cypher só nos repositórios** | controladores e serviços não sabem que o banco é um grafo; trocar o banco mexe só nessa camada |
| **A relação fica num repositório próprio** (`ParticipacaoRepository`), não mapeada dentro das entidades | com o mapeamento automático do Spring Data, salvar um personagem regravaria também as suas arestas — um `PUT` podia apagar participações sem querer — e as respostas teriam ciclos (personagem → evento → personagem). Assim cada entidade é gravada sem tocar nas arestas (há teste para isso) |
| **Erros do banco traduzidos num só lugar** (`TratadorDeErros`) | a exceção do driver nunca chega ao cliente; vira 409 ou 503 no formato padrão |
| **Endereço e senha do banco por variáveis de ambiente** (`NEO4J_URI`, `NEO4J_USERNAME`, `NEO4J_PASSWORD`) | a mesma API roda contra outro Neo4j sem recompilar; os valores padrão batem com o `docker-compose.yml` |

---

## 8. Rotas novas

As rotas de `personagens` da Etapa 06 continuam iguais.

### 8.1 Eventos

| Método | Rota | O que faz | Sucesso | Erros possíveis |
|---|---|---|---|---|
| `GET` | `/api/eventos` | lista todos, em ordem alfabética | **200** + lista | 503 |
| `GET` | `/api/eventos?nome={termo}` | lista os que têm o termo no nome (sem diferenciar maiúsculas) | **200** + lista | 503 |
| `GET` | `/api/eventos/{id}` | consulta um evento | **200** + objeto | 404, 503 |
| `POST` | `/api/eventos` | cria um evento | **201** + objeto + `Location` | 400, 409, 415, 503 |
| `PUT` | `/api/eventos/{id}` | altera um evento (substituição completa; participações preservadas) | **200** + objeto | 400, 404, 415, 503 |
| `DELETE` | `/api/eventos/{id}` | exclui o evento e as participações dele | **204** | 404, 503 |

### 8.2 Participações

| Método | Rota | O que faz | Sucesso | Erros possíveis |
|---|---|---|---|---|
| `GET` | `/api/personagens/{id}/eventos` | eventos de que o personagem participou, por nome do evento | **200** + lista de `{evento, descricao}` | 404, 503 |
| `GET` | `/api/personagens/{id}/eventos/{eventoId}` | consulta um vínculo (é o endereço devolvido no `Location`) | **200** + `{evento, descricao}` | 404, 503 |
| `GET` | `/api/eventos/{id}/participantes` | personagens que participaram do evento, por nome | **200** + lista de `{personagem, descricao}` | 404, 503 |
| `PUT` | `/api/personagens/{id}/eventos/{eventoId}` | vincula; corpo **opcional** `{"descricao": "..."}` | **201** + `Location` se criou; **200** se já existia (troca a descrição) | 400, 404, 503 |
| `DELETE` | `/api/personagens/{id}/eventos/{eventoId}` | desvincula | **204** | 404, 503 |

O vínculo usa `PUT` porque é **idempotente**: repetir a mesma requisição deixa o banco no mesmo
estado (nunca cria uma segunda aresta), e o endereço do vínculo é conhecido pelo cliente antes de
criá-lo.

---

## 9. Validações e erros de persistência

### 9.1 Validações

| Situação | Resposta |
|---|---|
| Evento sem `nome`, ou só com espaços | 400 — `nome`: "é obrigatório" |
| `nome` com 1 ou mais de 120 caracteres | 400 — "deve ter entre 2 e 120 caracteres" |
| `data` com mais de 40 caracteres | 400 — `data`: "deve ter no máximo 40 caracteres" |
| `descricao` do evento com mais de 500 caracteres | 400 — "deve ter no máximo 500 caracteres" |
| `descricao` da participação com mais de 300 caracteres | 400 — "deve ter no máximo 300 caracteres" |
| Vincular a personagem ou evento inexistente | 404 — diz qual das pontas não existe |
| Personagem (regras da Etapa 06) | iguais: nome, tamanhos, faixa de anos, morte ≥ nascimento |

Todos os problemas da requisição voltam **juntos**, um por campo, na ordem dos campos. A lógica de
juntar e ordenar os erros, que na Etapa 06 era só de personagens, foi extraída para
`ValidadorDeCampos` e é usada pelos três recursos.

### 9.2 Erros de persistência

| Falha | Como é tratada | Resposta |
|---|---|---|
| **Id repetido** — dois cadastros simultâneos calculam o mesmo próximo id | a criação grava com `CREATE` (e não com o `save()` do Spring Data, que faria um *upsert* e sobrescreveria o registro); a restrição única do banco recusa o segundo | **409 Conflito** — "O registro conflita com outro já gravado. Tente novamente." |
| **Banco fora do ar** | exceção do driver identificada mesmo quando chega embrulhada (desde a Etapa 06) | **503** — "O banco de dados não está acessível no momento." |
| **Registro inexistente** | o serviço confere antes de alterar, vincular ou excluir | **404** com a mensagem do caso |
| **Excluir uma entidade com relações** | `DETACH DELETE`: as arestas saem junto, nunca ficam "penduradas" | **204** |
| **Vincular duas vezes o mesmo par** | `MERGE` na aresta: não duplica | **200** com a descrição nova |
| **Qualquer outra falha do banco** | registrada no log, sem expor detalhes | **500** — "Ocorreu um erro inesperado no servidor." |

Formato da resposta 409 (o mesmo formato único de erro da Etapa 06):

```json
{
  "status": 409,
  "title": "Conflito",
  "detail": "O registro conflita com outro já gravado. Tente novamente.",
  "instance": "/api/personagens"
}
```

A colisão de id não pode ser provocada por uma requisição isolada (a API sempre calcula um id
livre), por isso ela é coberta por dois testes automatizados: `idRepetidoNoBancoViolaARestricao`
grava de propósito um `PER-0001` repetido direto no repositório e confirma que o banco recusa e que
o personagem original fica intacto; o teste do tratador confirma a resposta 409.

---

## 10. Exemplos de operações CRUD

Respostas reais, capturadas com a API rodando contra o Neo4j do `docker-compose.yml` (cabeçalhos
`Date` e `Transfer-Encoding` omitidos). Ao lado de cada operação, o Cypher equivalente: as
consultas de criação, busca por nome e participação são as escritas à mão nos repositórios; as de
busca por id, alteração e exclusão são geradas pelo Spring Data Neo4j, e o texto mostrado é a forma
equivalente em Cypher.

### 10.1 Evento

**Criar** — `CREATE (e:Evento {id: $id, nome: $nome, data: $data, descricao: $descricao})`

```
curl -X POST http://localhost:8080/api/eventos -H 'Content-Type: application/json' -d '{"nome":"Guerra das Rosas","data":"1455-1487","descricao":"Disputa pelo trono entre Lancaster e York."}'

HTTP/1.1 201
Location: /api/eventos/EVE-0005
Content-Type: application/json

{"id":"EVE-0005","nome":"Guerra das Rosas","data":"1455-1487","descricao":"Disputa pelo trono entre Lancaster e York."}
```

**Consultar todos** — `MATCH (e:Evento) RETURN e ORDER BY e.nome`

```
curl http://localhost:8080/api/eventos

HTTP/1.1 200
Content-Type: application/json

[{"id":"EVE-0001","nome":"Batalha de Bosworth","data":"1485-08-22","descricao":null},{"id":"EVE-0004","nome":"Derrota da Armada Espanhola","data":"1588","descricao":null},{"id":"EVE-0003","nome":"Execução de Maria Stuart","data":"1587-02-08","descricao":null},{"id":"EVE-0002","nome":"Reforma Inglesa","data":"1534","descricao":null}]
```

**Consultar por nome** — `MATCH (e:Evento) WHERE toLower(e.nome) CONTAINS toLower($nome) RETURN e ORDER BY e.nome`

```
curl http://localhost:8080/api/eventos?nome=reforma

HTTP/1.1 200
Content-Type: application/json

[{"id":"EVE-0002","nome":"Reforma Inglesa","data":"1534","descricao":null}]
```

**Consultar um** — `MATCH (e:Evento {id: $id}) RETURN e`

```
curl http://localhost:8080/api/eventos/EVE-0001

HTTP/1.1 200
Content-Type: application/json

{"id":"EVE-0001","nome":"Batalha de Bosworth","data":"1485-08-22","descricao":null}
```

**Atualizar** — `MATCH (e:Evento {id: $id}) SET e.nome = $nome, e.data = $data, e.descricao = $descricao`

```
curl -X PUT http://localhost:8080/api/eventos/EVE-0005 -H 'Content-Type: application/json' -d '{"nome":"Guerra das Duas Rosas","data":"1455-1487","descricao":"Disputa pelo trono entre Lancaster e York."}'

HTTP/1.1 200
Content-Type: application/json

{"id":"EVE-0005","nome":"Guerra das Duas Rosas","data":"1455-1487","descricao":"Disputa pelo trono entre Lancaster e York."}
```

**Excluir** — `MATCH (e:Evento {id: $id}) DETACH DELETE e`

```
curl -X DELETE http://localhost:8080/api/eventos/EVE-0005

HTTP/1.1 204
```

```
curl http://localhost:8080/api/eventos/EVE-0005

HTTP/1.1 404
Content-Type: application/problem+json

{"detail":"Não existe evento com id EVE-0005.","instance":"/api/eventos/EVE-0005","status":404,"title":"Recurso não encontrado"}
```

**Criar com dados inválidos**

```
curl -X POST http://localhost:8080/api/eventos -H 'Content-Type: application/json' -d '{"nome":"","data":"entre o fim do século XV e o começo do século XVI"}'

HTTP/1.1 400
Content-Type: application/problem+json

{"detail":"A requisição tem 2 campo(s) inválido(s).","instance":"/api/eventos","status":400,"title":"Dados inválidos","erros":[{"campo":"nome","mensagem":"é obrigatório"},{"campo":"data","mensagem":"deve ter no máximo 40 caracteres"}]}
```

### 10.2 Participação

Exemplos feitos com o evento `EVE-0005` acima ainda existindo.

**Criar o vínculo** — `MATCH (p:Personagem {id: $personagem}) MATCH (e:Evento {id: $evento}) MERGE (p)-[r:PARTICIPOU_DA]->(e) SET r.descricao = $descricao`

```
curl -X PUT http://localhost:8080/api/personagens/PER-0004/eventos/EVE-0005 -H 'Content-Type: application/json' -d '{"descricao":"Último rei da Casa de York."}'

HTTP/1.1 201
Location: /api/personagens/PER-0004/eventos/EVE-0005
Content-Type: application/json

{"evento":{"id":"EVE-0005","nome":"Guerra das Duas Rosas","data":"1455-1487","descricao":"Disputa pelo trono entre Lancaster e York."},"descricao":"Último rei da Casa de York."}
```

**Atualizar o vínculo** (mesma requisição, outra descrição — o `MERGE` não duplica a aresta)

```
curl -X PUT http://localhost:8080/api/personagens/PER-0004/eventos/EVE-0005 -H 'Content-Type: application/json' -d '{"descricao":"Morreu em Bosworth, fim da guerra."}'

HTTP/1.1 200
Content-Type: application/json

{"evento":{"id":"EVE-0005","nome":"Guerra das Duas Rosas","data":"1455-1487","descricao":"Disputa pelo trono entre Lancaster e York."},"descricao":"Morreu em Bosworth, fim da guerra."}
```

**Consultar pelo personagem** — `MATCH (:Personagem {id: $personagem})-[r:PARTICIPOU_DA]->(e:Evento) RETURN e, r.descricao ORDER BY e.nome`

```
curl http://localhost:8080/api/personagens/PER-0004/eventos

HTTP/1.1 200
Content-Type: application/json

[{"evento":{"id":"EVE-0001","nome":"Batalha de Bosworth","data":"1485-08-22","descricao":null},"descricao":null},{"evento":{"id":"EVE-0005","nome":"Guerra das Duas Rosas","data":"1455-1487","descricao":"Disputa pelo trono entre Lancaster e York."},"descricao":"Morreu em Bosworth, fim da guerra."}]
```

**Consultar pelo evento** — `MATCH (p:Personagem)-[r:PARTICIPOU_DA]->(:Evento {id: $evento}) RETURN p, r.descricao ORDER BY p.nome`

```
curl http://localhost:8080/api/eventos/EVE-0001/participantes

HTTP/1.1 200
Content-Type: application/json

[{"personagem":{"id":"PER-0001","nome":"Henrique VII","dinastia":"Casa Tudor","nascimento":1457,"morte":1509,"regiao":"Inglaterra"},"descricao":null},{"personagem":{"id":"PER-0004","nome":"Ricardo III","dinastia":"Casa York","nascimento":1452,"morte":1485,"regiao":"York"},"descricao":null}]
```

**Excluir o vínculo** — `MATCH (:Personagem {id: $personagem})-[r:PARTICIPOU_DA]->(:Evento {id: $evento}) DELETE r`

```
curl -X DELETE http://localhost:8080/api/personagens/PER-0004/eventos/EVE-0005

HTTP/1.1 204
```

```
curl -X DELETE http://localhost:8080/api/personagens/PER-0004/eventos/EVE-0005

HTTP/1.1 404
Content-Type: application/problem+json

{"detail":"O personagem PER-0004 não participa do evento EVE-0005.","instance":"/api/personagens/PER-0004/eventos/EVE-0005","status":404,"title":"Recurso não encontrado"}
```

**Vincular a um evento inexistente**

```
curl -X PUT http://localhost:8080/api/personagens/PER-0004/eventos/EVE-9999 -H 'Content-Type: application/json' -d '{}'

HTTP/1.1 404
Content-Type: application/problem+json

{"detail":"Não existe evento com id EVE-9999.","instance":"/api/personagens/PER-0004/eventos/EVE-9999","status":404,"title":"Recurso não encontrado"}
```

### 10.3 Personagem

O CRUD de personagens está documentado na [Etapa 06, item 7](etapa-06.md#7-exemplos-de-requisições-e-respostas).
Nesta etapa só mudou a gravação do `POST`, que passou a usar `CREATE` (item 9.2).

---

## 11. Persistência entre reinicializações

Roteiro executado e registrado em [`persistencia-reinicio.txt`](evidencias/etapa-07/persistencia-reinicio.txt):

1. Com tudo ligado, cria o evento **"Tratado de Edimburgo"** (`POST`, 201, `EVE-0005`) e vincula
   **Elizabeth I** a ele (`PUT`, 201).
2. **Encerra a API** e **reinicia o contêiner do Neo4j** (`docker compose restart neo4j`, depois
   `docker compose up -d --wait`).
3. **Liga a API de novo** (`java -jar api/target/api-0.7.0.jar`). O log não mostra carga do acervo,
   porque o banco não estava vazio.
4. `GET /api/eventos/EVE-0005` → **200** com os mesmos dados; `GET /api/personagens/PER-0003/eventos`
   → a participação continua lá, com a descrição gravada antes do reinício.
5. Limpeza: `DELETE /api/eventos/EVE-0005` → 204, e as participações de Elizabeth I voltam a ser
   só as do acervo.

A situação inversa também é coberta: **o que é apagado continua apagado** depois de reiniciar — a
carga do acervo de exemplo não recoloca personagens ou eventos excluídos (item 6.2, testes
`eventosExcluidosNaoVoltamAoReiniciar` e `personagensExcluidosNaoVoltamAoReiniciar`).

Os dados sobrevivem porque ficam no volume Docker `neo4j-dados`, fora do contêiner. Só
`docker compose down -v` os apaga (item 6.4).

---

## 12. Como executar e testar

Pré-requisitos (os mesmos da Etapa 06): **Docker Desktop** ligado e **JDK 21** com a variável
`JAVA_HOME` apontando para ele.

```bash
docker compose up -d --wait   # banco (item 6)
cd api
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

No PowerShell, se o `JAVA_HOME` apontar para outra versão do Java:
`$env:JAVA_HOME = 'C:\caminho\do\jdk-21'` antes do `mvnw`.

### 12.1 Coleção Postman

[`docs/postman/historia-em-grafos.postman_collection.json`](postman/historia-em-grafos.postman_collection.json)
— importe no Postman e use **Run collection**, ou rode na raiz do repositório:

```bash
npx newman run docs/postman/historia-em-grafos.postman_collection.json
```

São 7 pastas: as 4 de personagens da Etapa 06 e **5. Eventos**, **6. Participações** e
**7. Exclusão em cascata** (vincula, exclui o evento e confere que a participação saiu junto). A
coleção cria o que usa e apaga ao final; o acervo volta ao estado inicial.

Resultado real ([`newman.txt`](evidencias/etapa-07/newman.txt) e
[`relatorio-newman.html`](evidencias/etapa-07/relatorio-newman.html)): **30 requisições, 56
verificações, 0 falhas**.

### 12.2 Testes automatizados

```bash
cd api
./mvnw test                   # sobe um Neo4j descartável no Docker (Testcontainers)
```

Resultado: **59 testes, 0 falhas** (eram 33 na Etapa 06).

| Classe | Testes | O que cobre |
|---|---|---|
| `EventoTest` | 9 | CRUD de eventos, filtro, 404, 400 com os três campos, data numérica guardada como texto |
| `ParticipacaoTest` | 13 | vincular (201/200, com e sem corpo), consultar um vínculo (o endereço do `Location`), não duplicar, 404 de cada ponta, 400, desvincular, `PUT` de personagem e de evento **preservam** as participações, exclusão em cascata pelos dois lados, banco da Etapa 06 recebendo os eventos |
| `CriacaoPersonagemTest` | 11 | + `idRepetidoNoBancoViolaARestricao` |
| `TratadorDeErrosTest` | 5 | + `violacaoDeRestricaoViraConflito` (409) |
| `ConsultaPersonagemTest`, `AlteracaoExclusaoPersonagemTest` | 7 + 7 | personagens (Etapa 06) |
| `CargaInicialTest` | 4 | carga com banco desligado, arquivo ausente, e contagem 6 / 4 / 6 |
| `CargaNoBancoRealTest` | 2 | personagens ou eventos apagados pela API **não voltam** quando a aplicação reinicia |
| `ApiApplicationTest` | 1 | a aplicação sobe |

---

## 13. Matriz de evidências

| Requisito | Código | Teste | Evidência |
|---|---|---|---|
| Banco de dados | [`docker-compose.yml`](../docker-compose.yml), [`application.properties:6`](../api/src/main/resources/application.properties) | todos os testes de integração usam Neo4j real | `neo4j-modelo.txt` |
| Duas entidades | [`Personagem.java:10`](../api/src/main/java/br/historiaemgrafos/api/personagem/Personagem.java), [`Evento.java:10`](../api/src/main/java/br/historiaemgrafos/api/evento/Evento.java) | `EventoTest` | `01-get-eventos.png`, `02-get-evento-por-id.png` |
| Relacionamento | [`ParticipacaoRepository.java:85`](../api/src/main/java/br/historiaemgrafos/api/participacao/ParticipacaoRepository.java) (`MERGE`), `:96` (`DELETE r`) | `ParticipacaoTest` | `03-get-eventos-do-personagem.png`, `04-get-participantes.png` |
| CRUD | [`EventoController.java:29-52`](../api/src/main/java/br/historiaemgrafos/api/evento/EventoController.java), [`ParticipacaoController.java:27-59`](../api/src/main/java/br/historiaemgrafos/api/participacao/ParticipacaoController.java) | `EventoTest`, `ParticipacaoTest` | `newman.txt`, `05-relatorio-newman.png` |
| Persistência entre reinicializações | volume em [`docker-compose.yml:15`](../docker-compose.yml); [`MarcadorDeCarga.java:29`](../api/src/main/java/br/historiaemgrafos/api/carga/MarcadorDeCarga.java) (o apagado não volta) | `CargaNoBancoRealTest` (2) | `persistencia-reinicio.txt` |
| Validações | [`EventoEntrada.java:13-20`](../api/src/main/java/br/historiaemgrafos/api/evento/EventoEntrada.java), [`ParticipacaoEntrada.java:7`](../api/src/main/java/br/historiaemgrafos/api/participacao/ParticipacaoEntrada.java), [`ValidadorDeCampos.java:41`](../api/src/main/java/br/historiaemgrafos/api/validacao/ValidadorDeCampos.java) | `recusaEventoInvalido`, `descricaoLongaRecusada` | item 10.1 (400) |
| Erros de persistência | [`TratadorDeErros.java:47`](../api/src/main/java/br/historiaemgrafos/api/erro/TratadorDeErros.java) (503), `:55` (409); `CREATE` em [`EventoRepository.java:20`](../api/src/main/java/br/historiaemgrafos/api/evento/EventoRepository.java) e [`PersonagemRepository.java:24`](../api/src/main/java/br/historiaemgrafos/api/personagem/PersonagemRepository.java) | `violacaoDeRestricaoViraConflito`, `idRepetidoNoBancoViolaARestricao`, `excluirEventoRemoveParticipacoes` | item 9.2 |
| Baixo acoplamento | pacotes `personagem/`, `evento/`, `participacao/` (controlador → serviço → repositório) | `alterarEntidadesPreservaParticipacoes` | item 7 |
| Criação do banco | [`CargaInicial.java:44`](../api/src/main/java/br/historiaemgrafos/api/carga/CargaInicial.java), [`esquema.cypher`](banco/esquema.cypher) | `bancoComPersonagensESemEventosRecebeEventos` | `neo4j-modelo.txt` |

---

## 14. Evidências

Pasta [`docs/evidencias/etapa-07/`](evidencias/etapa-07/):

| Arquivo | Conteúdo |
|---|---|
| `01-get-eventos.png` | `GET /api/eventos` no navegador: os 4 eventos do acervo, em ordem alfabética |
| `02-get-evento-por-id.png` | `GET /api/eventos/EVE-0001` |
| `03-get-eventos-do-personagem.png` | `GET /api/personagens/PER-0003/eventos`: as participações de Elizabeth I |
| `04-get-participantes.png` | `GET /api/eventos/EVE-0001/participantes`: Henrique VII e Ricardo III |
| `05-relatorio-newman.png` | resumo do relatório do newman: 30 requisições, 56 verificações, 0 falhas |
| `relatorio-newman.html` | relatório completo do newman |
| `newman.txt` | saída do newman no terminal |
| `persistencia-reinicio.txt` | o roteiro do item 11, com todas as requisições e respostas |
| `neo4j-modelo.txt` | o `esquema.cypher` rodado no contêiner, as restrições, a contagem de nós e arestas, as 6 participações e os nós de controle da carga |

---

## 15. Próximas etapas

- Acrescentar a entidade `Local` e as demais relações da proposta (`PAI_DE`, `GOVERNOU`, `NASCEU_EM`,
  `CONTEM`…), com o catálogo de tipos.
- Ligar as telas do front à API, no lugar do json-server.
- Autenticação do curador para as operações de escrita.
