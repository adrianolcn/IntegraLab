# Contribuir com o IntegraLab

## Pré-requisitos

- Java 17
- Node.js 20.19+ ou 22.13+ e npm
- Docker Compose
- PostgreSQL local (subido pelo Compose)

## Configuração local

Clone o repositório e suba o banco:

```bash
git clone https://github.com/adrianolcn/IntegraLab.git
cd IntegraLab
cp .env.example .env
docker compose up -d
```

O backend exige `JWT_SECRET` com pelo menos 32 bytes. Gere uma chave temporária no terminal antes de executá-lo:

```bash
export JWT_SECRET="$(openssl rand -hex 32)"
cd backend
./mvnw spring-boot:run
```

No PowerShell, use o bloco de geração de chave mostrado no README, atribua o resultado a `$env:JWT_SECRET` e rode `mvnw.cmd spring-boot:run`. Os valores locais do banco estão configurados para `localhost:5432`; use `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` para sobrescrevê-los.

Em outro terminal:

```bash
cd frontend
npm ci
npm run dev
```

O frontend abre em `http://localhost:5173` e usa `http://localhost:8080` como API no modo de desenvolvimento.

## Validação antes de abrir PR

```bash
cd backend
./mvnw clean compile test
cd ../frontend
npm ci
npm run validate:theory
npm run lint
npm run build
npx playwright install chromium
npm run test:e2e
```

Os workflows `Backend CI` e `Frontend CI` executam essas validações no GitHub Actions. Os testes de integração do backend precisam de PostgreSQL; suba o serviço pelo Docker Compose antes de executá-los localmente.

## Branches e pull requests

- Crie uma branch a partir de `main`, por exemplo `feature/nova-aula` ou `fix/validacao-json`.
- Mantenha commits pequenos e com mensagens descritivas.
- Não inclua `.env`, credenciais, `node_modules`, `target` ou `dist`.
- Descreva o que mudou e confira os dois workflows de CI antes de integrar.

Para entregas dependentes, uma branch pode partir da etapa anterior. Informe no PR sua base, escopo, exclusões, critérios de aceite e ordem de integração. A sequência atual está em [release-plan.md](release-plan.md).

Mudanças na jornada devem executar a suíte com API e PostgreSQL reais, conforme o [README do frontend](../frontend/README.md). O workflow `Learning Integration CI` verifica esse fluxo sem mocks. Use banco descartável.
