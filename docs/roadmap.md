# Roadmap do IntegraLab

Atualizado em 05/12/2026. Os nove PRs de consolidação foram integrados à `main` com checks aprovados. Uma sequência separada de hardening está em revisão; consulte o [plano de entrega](release-plan.md) e os [critérios de prontidão](production-readiness.md). A publicação em Vercel/Render/Neon continua pendente de conexão às contas e validação do ambiente final.

## ✅ Concluído
- **Infraestrutura Base**: Monorepo configurado, PostgreSQL via Docker, Flyway, CI com GitHub Actions.
- **Camada de Acesso**: Cadastro, Login e JWT.
- **Catálogo Base**: Motor para renderização de trilhas, módulos e missões.
- **Experiência do Usuário (UX/UI)**: Design system customizado em React/Tailwind com Glassmorphism, temas claro e escuro (persistem preferências) e suporte i18n bilíngue nativo.
- **Gamificação Simples**: Progressão por XP, níveis (levels) e regras para visualização/completude de trilhas.
- **Camada de Teoria**: Criação de `TheoryLesson`, `ConceptNotes`, `FlowViewer` e players de diagramação de redes em tempo real.
- **Progresso Interativo**: Rastreamento da visualização das aulas, engine de quizzes imbutidos com notas persistentes e aviso pedagógico pre-missão sem bloqueio hard.
- **Sandbox Seguro**: Simulação determinística executada pelo backend, sem chamadas externas; o endpoint de simulação é público e pode ser usado sem conta.
- **Validação Estruturada de Missões**: Validadores de JSONPath simples e de headers HTTP, com missões práticas conectadas ao mesmo formato de requisição do Sandbox.
- **Cobertura da Trilha HTTP Inicial**: Os sete módulos têm aula teórica e pelo menos uma missão prática relacionada, com conteúdo e opções em português e inglês.

## Consolidação integrada à main

1. Estabilização da segurança, validadores e configuração de execução/deploy.
2. Cobertura dos sete módulos HTTP com aulas e missões relacionadas, incluindo migration V26.
3. Jornada e recomendações ligadas ao catálogo e progresso do aluno.
4. Testes Playwright da interface com API controlada.
5. Navegação mobile e acessibilidade de formulários e feedback.
6. Persistência com JWT por e-mail e registro de prática após executar o sandbox.
7. Jornada com API/PostgreSQL reais; correções de concorrência e serialização dos cenários.
8. Atualização pontual de dependência vulnerável das ferramentas do frontend.
9. Documentação da entrega, critérios de aceite e pendências de publicação.

## Antes da publicação

- Conferir os workflows da `main` após a integração.
- Configurar Neon, Render e Vercel com credenciais e URLs reais.
- Validar migrations, CORS, TLS, deep links e o fluxo completo no ambiente publicado.
- Definir logs/monitoramento, responsáveis e backup/recuperação do banco.

Os arquivos de configuração de deploy estão versionados. Testes locais e CI não comprovam que produção está disponível.

## Próxima expansão de conteúdo

**Autenticação Avançada** está planejada: OAuth2, refresh tokens e cookies HTTP-only. Ainda não existe uma trilha correspondente nas migrations desta entrega.

Critério de entrada: trilha HTTP consolidada e demonstração publicada validada. A nova trilha deve ter escopo próprio, aulas PT/EN, ConceptNotes, quizzes, missões e critérios de aceite antes da implementação.

## 🚀 Próximos Passos (Futuro)
- Integrações avançadas focadas em Webhooks e eventos do servidor.
- Suporte a chamadas HTTP reais na sandbox de forma sandboxed (ou em containeres isolados).
- Integração de GraphQL, testador de mutations e queries.
- Integração de microsserviços via gRPC.
- Ranking global e gamificação social avançada (Leaderboards e Conquistas Dinâmicas).
