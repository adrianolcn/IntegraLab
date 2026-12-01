# Architecture

## Visão Geral
IntegraLab é composto por um monorepo que hospeda tanto a aplicação frontend (SPA) quanto a API backend.

## Backend
- **Framework:** Spring Boot 4.0.6
- **Linguagem:** Java 17
- **Banco de Dados:** PostgreSQL (via Spring Data JPA e Flyway)
- **Autenticação:** Spring Security e JWT.
- **Estrutura de Pacotes:** Domain-driven com pastas como `auth`, `users`, `tracks`, `common`.

## Frontend
- **Framework:** React com TypeScript
- **Bundler:** Vite
- **Estilização:** TailwindCSS com suporte a temas (Dark/Light/System)
- **Roteamento:** React Router
- **Internacionalização:** `react-i18next` (pt-BR e en)
- **Estado de Autenticação:** `AuthContext` armazenando JWT em `localStorage`.

## Banco de Dados
PostgreSQL em container Docker para desenvolvimento. Flyway gerencia as migrações, garantindo um versionamento confiável do esquema.

## Sandbox HTTP
O frontend envia as requisições de demonstração para o endpoint público `/api/sandbox/http/request`. O backend executa regras simuladas e determinísticas, sem chamadas de rede externas. O endpoint é público para que as aulas e a prática inicial não exijam cadastro.

## Integrações Futuras
A arquitetura foi pensada para suportar integrações avançadas:
- Motores de simulação visual de fluxo de requisição (`@xyflow/react`).
- Arquiteturas orientadas a eventos (Kafka/RabbitMQ) no motor de simulação.
