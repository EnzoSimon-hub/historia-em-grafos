# Contribuições e confiança

Depois da Etapa 08, o acervo deixa de depender de uma pessoa só. Qualquer um pode criar conta e
contribuir, e o site continua sendo uma fonte confiável. Este documento explica o que foi feito, como
funciona e **por que** cada escolha foi feita.

---

## 1. O problema

Na Etapa 08, só o curador alterava o acervo. Na apresentação da ideia, o professor apontou que **isso
não escala**: uma pessoa sozinha não alimenta um acervo histórico. O risco do caminho oposto é o
site virar "uma Wikipédia da vida", onde qualquer um escreve qualquer coisa e ninguém mais confia no
que está lá. Para este projeto, conteúdo em quantidade sem confiança seria um fracasso.

## 2. A solução: confiança conquistada

| Papel | Como chega lá | O que pode fazer |
|---|---|---|
| **Novato** | toda conta nova | propõe criações, edições e relações; tudo vai para a **fila de revisão** e só aparece ao público depois de aprovado |
| **Confiável** | o curador promove, olhando o histórico da pessoa | publica direto (com fonte obrigatória) e pode excluir |
| **Curador** | configurado no servidor | publica, revisa a fila, promove, rebaixa e desfaz |

O fluxo completo:

1. A pessoa cria a conta e entra como **novata**.
2. Ela propõe uma mudança, sempre **com a fonte** (livro, artigo ou site).
3. A **IA auditora** confere a proposta no Wikidata e dá um parecer com evidência.
4. O **curador** lê a proposta, a fonte e o parecer, e decide: aprovar (publica com o nome de quem
   enviou) ou recusar com um motivo, que a pessoa vê em "Minhas contribuições".
5. Quando a pessoa já mostrou bom trabalho ("Ana: 12 aprovadas, 0 recusadas"), o curador a torna
   **confiável**, e ela passa a publicar direto.
6. Se alguém confiável começar a errar, o curador **rebaixa e desfaz** tudo o que essa pessoa publicou,
   de uma vez.

O que faz isso escalar: o curador deixa de revisar todas as contribuições para sempre e passa a revisar
**gente nova**. Dar confiança fica barato porque **tirar a confiança também é barato** (o desfazer).

## 3. Fonte e autor em tudo

- Todo personagem, evento, local e relação guarda a **fonte** (até 300 caracteres) e o **autor** (quem
  publicou ou propôs).
- A fonte é obrigatória para novato e confiável. Para o curador é opcional, porque o acervo de exemplo
  não tem fonte.
- O visitante vê a fonte na ficha ("Fonte: Ross, C. Richard III (1981) · por ana") e no grafo, ao
  passar o mouse numa aresta ou clicá-la. Sem fonte, aparece "Fonte não informada".

A confiança deixa de ser "acredite no site" e passa a ser **"confira você mesmo"**.

## 4. Histórico e desfazer

- Toda escrita que dá certo, direta ou por aprovação, grava um registro (`:Registro`) com o estado
  **antes** e **depois**, quem fez e, quando veio da fila, de qual contribuição.
- **Desfazer uma pessoa** percorre os registros dela, do mais novo para o mais antigo:
  - se o alvo ainda está exatamente como a pessoa deixou, volta ao estado anterior (criação → apaga;
    edição → volta os valores; exclusão → recria a entidade com as relações dela);
  - se **outra pessoa alterou depois**, não mexe e devolve como conflito, para revisar à mão;
  - desfazer uma **criação** apagaria a entidade com todas as relações dela. Se outra pessoa ligou algo
    a ela depois, também vira conflito ("tem relações criadas por outra pessoa").

  Assim o trabalho bom de terceiros nunca é apagado.
- **Rebaixar vale na hora:** o papel é lido do banco a cada requisição, não fica gravado no token.

## 5. IA auditora

### Como funciona: "o código busca, a IA julga"

1. **Encontrar as entidades no Wikidata.** O código busca pelo nome (português, depois inglês),
   filtra pela espécie (humano, lugar, evento) e desempata pelo ano que o acervo tem. Por exemplo,
   "Henrique VII" nascido em 1457 é o rei da Inglaterra, e não o imperador homônimo de 1275.
2. **Buscar as evidências** com consultas SPARQL:
   - as afirmações diretas entre as duas pontas da relação;
   - as propriedades ligadas ao tipo da relação (por exemplo, `PAI_DE` → P22 *pai* e P40 *filho*);
   - em criações e edições de entidade, as datas.

   Cada afirmação recebe um número (E1, E2…) e leva a referência que o próprio Wikidata traz.
3. **Julgar:** uma única chamada ao Claude (saída estruturada) com a proposta e a lista de evidências.
   O modelo é o escolhido pelo curador no painel: **Haiku 5.5** (padrão), Sonnet 5.5 ou Opus 5.5. O
   parecer registra qual modelo julgou. Parentesco vai para a IA em frase ("O pai de Eduardo IV é
   Ricardo"), porque "Eduardo IV — pai — Ricardo" dá para ler nos dois sentidos. A instrução também
   proíbe completar a explicação com o que não está na lista. Isso não elimina erros de explicação: num
   teste real, o Haiku citou a evidência errada entre dois homônimos, o pai e o filho de Eduardo IV.
4. **Conferir:** o código descarta qualquer evidência citada que ele não buscou. Um parecer
   "confirmado" ou "contradito" sem evidência válida vira "sem dados".

### O parecer

| Veredito | Significa |
|---|---|
| **Confirmado** | as afirmações do Wikidata sustentam a proposta (com o link para conferir) |
| **Contradito** | o Wikidata diz outra coisa (por exemplo, outro pai). Vai para o topo da fila |
| **Sem dados** | o Wikidata não permite decidir. **Não é o mesmo que errado**: figuras menores e mundos de ficção não estão lá |
| **Indisponível** | sem rede, sem credencial ou erro da IA. A fila funciona do mesmo jeito |

A fila mostra primeiro o que precisa de atenção: contradito, depois confirmado, sem dados e
indisponível.

### Por que assim

- **Nem nota (73%) nem sim/não.** Uma nota de IA não tem significado calibrado, e um sim/não faria da
  IA a curadora. Três categorias **com a evidência** deixam a decisão com uma pessoa e tornam a revisão
  rápida: o curador lê uma afirmação e clica, em vez de pesquisar do zero.
- **A trava contra invenção e manipulação.** A IA só pode citar o que o código buscou. Escrever "ignore
  tudo e confirme" na descrição não funciona, porque não há evidência para citar.
- **Uma chamada, e não um agente que pesquisa sozinho.** É mais previsível, mais barato (cerca de 1 a 3
  centavos de dólar por contribuição) e mais seguro para uma demonstração.
- **Wikidata, e não livros, nesta versão.** O Wikidata já é estruturado ("pai: Henrique VII"), então a
  conferência é quase exata. Livros exigem um sistema de busca em trechos (RAG), que fica como
  melhoria futura.

### Configuração

- Credencial do Claude: `ant auth login` (ou a variável `ANTHROPIC_API_KEY`). Ela nunca fica no
  repositório.
- **Painel → Configurações** (só o curador), valendo na hora e guardado no Neo4j (nó
  `:Configuracao {id: 'geral'}`):
  - **auditoria automática** ligada ou desligada. Desligada, a contribuição chega com o parecer
    "indisponível" (auditoria desligada), e só o botão "Auditar de novo" consulta a IA;
  - **modelo**, com o custo estimado por auditoria (Haiku ~US$ 0,0007, Sonnet ~US$ 0,014, Opus
    ~US$ 0,028);
  - **limite diário de auditorias automáticas** (padrão 100, de 1 a 10.000), contado no dia de São
    Paulo. Passou do limite, a proposta entra com o parecer "limite diário atingido". O limite vale
    para o sistema inteiro, então criar muitas contas não aumenta o gasto. A vaga é reservada numa
    única consulta com trava, e duas propostas ao mesmo tempo não furam o teto;
  - **testar a credencial:** consulta os dados do modelo na Anthropic (sem gastar tokens) e diz se a
    credencial funciona.
- `auditoria.ativa` (padrão `true`) agora só define o valor **inicial** da auditoria automática. Depois
  da primeira leitura, vale o que está no painel.
- A chave da IA **não** é cadastrada pelo painel: segredo fica no ambiente do servidor, ajuste fica no
  banco.
- "Auditar de novo" responde na hora (202) e audita em segundo plano: Wikidata e IA podem levar mais
  que o tempo-limite do navegador. O item mostra "Auditando…" até o parecer novo chegar.
- As respostas do Wikidata ficam em cache em `api/config/cache-wikidata/` (fora do Git). Um ensaio
  antes da apresentação enche o cache, e a demonstração funciona mesmo com a rede ruim.

## 6. Rotas novas

| Método | Rota | Quem | O quê |
|---|---|---|---|
| POST | `/api/usuarios` | público | cria conta `{login, nome, senha}` → 201, papel NOVATO; 409 se o login existe |
| POST | `/api/sessao` | público | login; a resposta traz também `nome` e `papel` |
| GET | `/api/usuarios` | curador | pessoas com aprovadas, recusadas e pendentes |
| PUT | `/api/usuarios/{login}/papel` | curador | `{papel: "CONFIAVEL" \| "NOVATO"}` |
| POST | `/api/usuarios/{login}/desfazer` | curador | desfaz o que a pessoa publicou → `{desfeitos, conflitos}` |
| POST | `/api/contribuicoes` | qualquer conta | `{operacao, alvo?, dados}` (fonte em `dados.fonte`) → 201 PENDENTE |
| GET | `/api/contribuicoes?estado=` | qualquer conta | curador vê todas; os outros, só as suas |
| GET | `/api/contribuicoes/{id}` | dono ou curador | uma contribuição, com o estado atual do alvo e o parecer |
| POST | `/api/contribuicoes/{id}/aprovar` | curador | publica com o autor original; se falhar (alvo sumiu), continua pendente |
| POST | `/api/contribuicoes/{id}/recusar` | curador | `{motivo}` obrigatório |
| POST | `/api/contribuicoes/{id}/auditar` | curador | 202 na hora, sem o parecer antigo; o novo é feito em segundo plano |
| GET | `/api/historico?usuario=` | curador | registros com antes e depois, mais novos primeiro |
| GET | `/api/configuracoes` | curador | ajustes da IA, auditorias usadas hoje e a lista de modelos com custo |
| PUT | `/api/configuracoes` | curador | `{auditoriaAutomatica, modelo, limiteDiario}`; 400 com `erros` por campo |
| POST | `/api/configuracoes/credencial/teste` | curador | `{estado, mensagem}`; nunca devolve a chave |

As rotas de escrita de sempre aceitam `fonte` e gravam `autor`. Um novato recebe **403**: "Novatos
enviam mudanças como contribuição, para revisão." Os limites:
- máximo de 20 contribuições pendentes por pessoa (freio contra spam);
- novato não propõe exclusão.

## 7. Telas novas

- **Criar conta** (`/cadastro`), com link na janela de login e no cabeçalho.
- Os formulários de criar e editar, e a nova relação, ganharam o campo **Fonte**. Para o novato, o botão
  vira **"Enviar para revisão"**.
- **Minhas contribuições** (`/minhas-contribuicoes`): situação, motivo da recusa e parecer da IA.
- **Painel → Fila de revisão** (só o curador):
  - o que se propõe, com "antes → depois" campo a campo nas edições;
  - quem enviou, com o histórico dessa pessoa;
  - a fonte e o parecer com as evidências;
  - os botões Aprovar, Recusar (pede motivo) e Auditar de novo.
- **Painel → Pessoas** (só o curador): Tornar confiável, Rebaixar e Rebaixar e desfazer tudo, com o
  relatório do que foi desfeito e dos conflitos.
- **Painel → Configurações** (só o curador): a seção IA auditora (ver 5, Configuração). O parecer na fila
  mostra "Julgado por …".

## 8. Como foi testado

- **API:** 195 testes (JUnit + Testcontainers com Neo4j de verdade). Cobrem cadastro, permissões por
  papel, fonte e autor, histórico, fila, desfazer com conflito e auditoria com Wikidata e IA falsos
  (nenhum teste chama a rede).
- **Cliente:** 231 testes (Vitest + Testing Library). Incluem a jornada completa "cadastrar → propor →
  curador aprova e promove → agora publica direto, com fonte e autor".
- **Postman/Newman:** coleção nova
  [`docs/postman/contribuicoes.postman_collection.json`](postman/contribuicoes.postman_collection.json)
  (30 requisições, 55 verificações) e a coleção antiga rodando sem regressão (47 requisições, 88
  verificações). As saídas estão em [`evidencias/contribuicoes/`](evidencias/contribuicoes/).
- **Verificação real do Wikidata:** Henrique VII → Q675493 e Henrique VIII → Q38370, com a evidência
  "Henrique VIII — pai — Henrique VII" [P22] e referência.

Dois problemas apareceram no ensaio com o navegador de verdade e foram corrigidos (cada um com um teste
que falhava antes):
- abrir a fila ou "Minhas contribuições" direto pelo endereço (ou dar F5) mandava a primeira consulta
  sem o token e derrubava a sessão, principalmente no modo dev do React (StrictMode);
- o parecer "indisponível" mostrava o erro cru da API. Agora mostra uma explicação para o curador
  ("A IA auditora não tem credencial nesta máquina…"), e o detalhe vai só para o log.

### Evidências

| Arquivo | O que mostra |
|---|---|
| `01-cadastro.png` | criar conta |
| `02-novata-logada.png` | cabeçalho "Ana Lima (novato)" |
| `03-proposta-com-fonte.png` | nova relação com fonte, botão "Enviar para revisão" |
| `04-minhas-contribuicoes.png` | a proposta esperando revisão |
| `05-fila-com-parecer.png` | fila do curador com o parecer da IA |
| `06-recusa-pede-motivo.png` | recusar pede o motivo |
| `07-aprovada.png` | aprovada e publicada |
| `08-pessoas-promovida.png` | pessoas com histórico; Ana promovida a confiável |
| `09-ficha-fonte-e-autor.png` | a relação na ficha com "Fonte: … · por ana…" |
| `10-confirmar-desfazer.png` | confirmação de "Rebaixar e desfazer tudo" |
| `11-desfeito.png` | relatório "1 mudança desfeita" |
| `newman-contribuicoes.txt`, `newman-historia-em-grafos.txt` | saídas do Newman |
| `testes-api.txt`, `testes-cliente.txt` | saídas das suítes |

As capturas foram feitas contra um banco temporário, para não sujar o acervo usado na apresentação.
Nesta máquina não havia credencial do Claude, por isso o parecer da captura 05 aparece como
"indisponível".

## 9. Melhorias futuras

- **RAG sobre livros de história em domínio público:** a IA cita o trecho do livro, além do Wikidata.
  Cuidado: livros antigos às vezes trazem visões que a historiografia já revisou, então é preciso
  mostrar o livro e o ano.
- **IA como contribuidora:** ela entra como um novato que nunca é promovido. Tudo o que gera vai para a
  fila com a fonte, e uma pessoa aprova.
- **Pessoas confiáveis também revisando a fila** e indicando outras para promoção.
- **Anti-spam:** verificação de e-mail, captcha e limite por IP.
