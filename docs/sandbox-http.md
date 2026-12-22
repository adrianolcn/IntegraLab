# Sandbox HTTP: arquitetura e limites

O Sandbox simula um conjunto pequeno de endpoints dentro da aplicação IntegraLab. O frontend envia o método, o path, os headers e o body para `POST /api/sandbox/http/request`; o backend avalia a requisição contra regras determinísticas e devolve status, headers, body, logs e dicas.

## Limites de segurança

- O Sandbox não faz chamadas HTTP externas e não funciona como proxy.
- Não executa código enviado pelo usuário.
- O endpoint de simulação é público para permitir que visitantes experimentem antes de criar uma conta.
- O progresso da aula continua vinculado à conta do aluno.

Por operar apenas com dados locais simulados, a requisição de sandbox não pode ser usada para acessar serviços ou redes de terceiros.

## Rotas simuladas

| Requisição | Resultado |
|---|---|
| `GET /products` | Lista de produtos de demonstração |
| `GET /products/1` | Detalhe do produto de demonstração |
| `GET /products/{id}` | `404` quando o produto não existe |
| `POST /products` | Cria um produto de demonstração |
| `GET /secure` | Simula autenticação Bearer Token |
| Outro método em uma dessas rotas | `405` |
| Outra rota | `404` |

Para `POST /products`, envie um objeto JSON no body, o header `Content-Type: application/json` e o campo obrigatório `name`. O Sandbox retorna `415` quando o tipo de conteúdo não é JSON, `400` quando falta o body e `422` quando falta `name`.

## Validação de missões

Missões estruturadas aceitam o JSON completo da requisição no formato usado pelo Sandbox:

```json
{
  "method": "POST",
  "path": "/products",
  "headers": { "Content-Type": "application/json" },
  "body": { "name": "Produto Demo" }
}
```

`JSON_PATH_EQUALS` percorre campos aninhados e índices de arrays em caminhos simples como `$.body.name` e `$.body.items[0].id`. `HEADER_EQUALS` compara o nome do header sem diferenciar maiúsculas de minúsculas e exige o valor configurado.
