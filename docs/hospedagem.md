# Hospedagem

Um contêiner só entrega o site e a API no mesmo endereço (`Dockerfile`, na raiz). O banco fica no
Neo4j Aura. Nenhum segredo entra no repositório nem na imagem: todos são variáveis do serviço.

| Variável | Valor |
|---|---|
| `NEO4J_URI` | endereço do Aura, começa com `neo4j+s://` |
| `NEO4J_USERNAME` | usuário do arquivo de credenciais do Aura |
| `NEO4J_PASSWORD` | senha do arquivo de credenciais do Aura |
| `CURADOR_USUARIO` | `curador` |
| `CURADOR_SENHA` | senha forte, diferente da usada no desenvolvimento (até 72 bytes) |
| `TOKEN_CHAVE` | pelo menos 32 caracteres aleatórios |
| `ANTHROPIC_API_KEY` | chave da IA auditora; sem ela o parecer fica indisponível e o resto funciona |
| `AUDITORIA_ATIVA` | `false`: só o curador gasta crédito, pelo botão "Auditar de novo" |

`AUDITORIA_ATIVA` é só o valor inicial. Depois que o curador salva a aba Configurações, vale o que
está guardado no banco. A porta vem da variável `PORT`, que o serviço define sozinho.

## Testar a imagem na própria máquina

```
docker build -t historia-em-grafos .
docker run --rm -p 8090:8080 --env-file CAMINHO_FORA_DO_REPOSITORIO historia-em-grafos
```

Os testes não rodam dentro da imagem, porque sobem um Neo4j no Docker. Rode `mvnw test` em `api/` antes.
