# Roadmap do IntegraLab

Atualizado em 22/12/2026. A consolidação (#1–#9), o hardening (#11–#16) e os ajustes de layout (#17–#20) estão na `main`. A última rodada antes da versão 1.0 (#21 em diante) está descrita no [plano de entrega](release-plan.md); os [critérios de prontidão](production-readiness.md) ficam para quando houver publicação. A versão 1.0 é a aplicação completa rodando localmente e validada no CI; hospedar é uma etapa futura e opcional, sem data.

## ✅ Concluído
- **Infraestrutura Base**: Monorepo configurado, PostgreSQL via Docker, Flyway, CI com GitHub Actions.
- **Camada de Acesso**: Cadastro, Login e JWT.
- **Catálogo Base**: Motor para renderização de trilhas, módulos e missões.
- **Experiência do Usuário (UX/UI)**: Design system customizado em React/Tailwind com Glassmorphism, temas claro e escuro (persistem preferências) e interface em português e inglês.
- **Gamificação Simples**: Progressão por XP, níveis (levels), conquistas no dashboard e regras para visualização/completude de trilhas.
- **Camada de Teoria**: Criação de `TheoryLesson`, `ConceptNotes`, `FlowViewer` e players de diagramação de redes em tempo real.
- **Progresso Interativo**: Rastreamento da visualização das aulas, engine de quizzes imbutidos com notas persistentes e aviso pedagógico pre-missão sem bloqueio hard.
- **Sandbox Seguro**: Simulação determinística executada pelo backend, sem chamadas externas; o endpoint de simulação é público e pode ser usado sem conta.
- **Validação Estruturada de Missões**: Validadores de JSONPath simples e de headers HTTP, com missões práticas conectadas ao mesmo formato de requisição do Sandbox.
- **Cobertura da Trilha HTTP Inicial**: Os sete módulos têm aula teórica e pelo menos uma missão prática relacionada, com aulas, missões, cenários, opções e feedback em português e inglês. O Sandbox responde no idioma da interface.
- **Conta do Aluno**: Troca e recuperação de senha, verificação de e-mail (dependem de SMTP configurado) e encerramento de sessão.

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

## Para fechar a versão 1.0

- Integrar as PRs do [plano de entrega](release-plan.md).
- Conferir os workflows da `main` após a integração.

## Publicação (etapa futura)

Não faz parte da versão 1.0. Pode gerar custos, por isso depende de uma decisão do responsável pelo projeto.

- Configurar Neon, Render e Vercel com credenciais e URLs reais.
- Validar migrations, CORS, TLS, deep links e o fluxo completo no ambiente publicado.
- Definir logs/monitoramento, responsáveis e backup/recuperação do banco.

Os arquivos de configuração de deploy estão versionados. Testes locais e CI não comprovam que produção está disponível.

## Próxima expansão de conteúdo

**Autenticação Avançada** está planejada: OAuth2, refresh tokens e cookies HTTP-only. Ainda não existe uma trilha correspondente nas migrations desta entrega.

Critério de entrada: trilha HTTP consolidada e versão 1.0 integrada. A nova trilha deve ter escopo próprio, aulas PT/EN, ConceptNotes, quizzes, missões e critérios de aceite antes da implementação.

## 🚀 Próximos Passos (Futuro)
- Integrações avançadas focadas em Webhooks e eventos do servidor.
- Suporte a chamadas HTTP reais na sandbox de forma sandboxed (ou em containeres isolados).
- Integração de GraphQL, testador de mutations e queries.
- Integração de microsserviços via gRPC.
- Ranking global e gamificação social avançada (Leaderboards e novas conquistas).
