# Plano de consolidação e publicação

> A sequência original #1–#9 foi concluída. Os PRs #11–#16 registram a revisão posterior de hardening, com escopos, checks e merges consultáveis individualmente. Os critérios atualizados de configuração, operação e aceite estão em [production-readiness.md](production-readiness.md).

Atualizado em 22/12/2026. As seções sobre #1–#9 abaixo são o registro de 05/12/2026.

## Versão 1.0

A versão 1.0 é a aplicação completa rodando localmente e validada no CI. Hospedagem não faz parte dela.

Integrar na `main` com merge commit, uma por vez, deixando a revisão final por último:

| Nº | PR | Escopo |
|---|---|---|
| 1 | [#21](https://github.com/adrianolcn/IntegraLab/pull/21) | Limite de requisições também em caminhos codificados |
| 2 | [#22](https://github.com/adrianolcn/IntegraLab/pull/22) | Sandbox: rotas e produtos inexistentes respondem 404 |
| 3 | [#23](https://github.com/adrianolcn/IntegraLab/pull/23) | Conquista ao concluir a trilha HTTP |
| 4 | [#24](https://github.com/adrianolcn/IntegraLab/pull/24) | Conquistas no dashboard |
| 5 | [#25](https://github.com/adrianolcn/IntegraLab/pull/25) | Erros do cliente respondem com o status 4xx correspondente |
| 6 | [#26](https://github.com/adrianolcn/IntegraLab/pull/26) | Paleta primária completa |
| 7 | [#27](https://github.com/adrianolcn/IntegraLab/pull/27) | Respostas e explicações entregues depois de o aluno responder |
| 8 | [#28](https://github.com/adrianolcn/IntegraLab/pull/28) | Resposta uniforme na recuperação de senha |
| 9 | [#29](https://github.com/adrianolcn/IntegraLab/pull/29) | E-mails sem distinção de maiúsculas (migration V29) |
| 10 | [#30](https://github.com/adrianolcn/IntegraLab/pull/30) | Revisão final do fluxo do aluno: legibilidade, conteúdo em inglês (migration V30) e esta documentação |

A #29 precisa entrar antes da revisão final: o Flyway aplica as migrations em ordem e recusa uma V29 que apareça depois da V30.

A #27 muda juntos o contrato do quiz na API e a tela que o usa: rode backend e frontend da mesma versão.

## Estado da entrega anterior

Os PRs #1 a #9 foram integrados à `main` em 05/12/2026, na ordem abaixo, com merge commits e checks aprovados antes de cada integração. O commit que concluiu a sequência é `6114203b2ca154e69b245f6c2c456af8e535da19`; seu conteúdo é idêntico ao da branch validada `delivery/09-release-plan`.

As branches `delivery/*` organizaram o trabalho anterior de `platform/*` e as correções encontradas durante a validação. As branches originais foram preservadas. A publicação em produção não foi feita.

Após os merges, [Frontend CI](https://github.com/adrianolcn/IntegraLab/actions/runs/47536631770) e [Learning Integration CI](https://github.com/adrianolcn/IntegraLab/actions/runs/47536631791) passaram na `main` em `6114203`. O [Backend CI](https://github.com/adrianolcn/IntegraLab/actions/runs/47536604213) passou em `db9d879`, último merge que alterou o backend.

Cada PR compara sua entrega com a anterior. A etapa da trilha HTTP, antes separada da sequência de frontend, agora é ancestral das etapas seguintes.

## PRs, branches e escopos

| PR | Branch | Base inicial | Escopo e aceite |
|---|---|---|---|
| [#1](https://github.com/adrianolcn/IntegraLab/pull/1) | `delivery/01-stabilize-base` | `main` | JWT obrigatório, sandbox público determinístico, validação JSON/headers, proteção dos gabaritos, V25, configuração de deploy e Vite runner compatível com Node 22.13. |
| [#2](https://github.com/adrianolcn/IntegraLab/pull/2) | `delivery/02-complete-http-track` | `delivery/01-stabilize-base` | V26 com duas missões introdutórias, aulas relacionadas, cenários, passos e traduções. Sete módulos HTTP com teoria e prática vinculadas. |
| [#3](https://github.com/adrianolcn/IntegraLab/pull/3) | `delivery/03-learning-journey` | `delivery/02-complete-http-track` | Jornada usa catálogo/progresso; dashboard recomenda teoria, quiz, sandbox ou missão e permite repetir consultas que falharam. |
| [#4](https://github.com/adrianolcn/IntegraLab/pull/4) | `delivery/04-frontend-e2e` | `delivery/03-learning-journey` | Playwright/Chromium e CI da interface com API controlada; jornada e navegação até o envio de missão. |
| [#5](https://github.com/adrianolcn/IntegraLab/pull/5) | `delivery/05-ux-accessibility` | `delivery/04-frontend-e2e` | Menu mobile, estados acessíveis, labels dos campos e anúncios de feedback, com regressões de navegação. |
| [#6](https://github.com/adrianolcn/IntegraLab/pull/6) | `delivery/06-sandbox-progress` | `delivery/05-ux-accessibility` | Resolve usuário pelo e-mail do JWT; grava prática após resposta do simulador. Navegar, JSON inválido e falha de rede não concluem a prática. |
| [#7](https://github.com/adrianolcn/IntegraLab/pull/7) | `delivery/07-real-api-e2e` | `delivery/06-sandbox-progress` | Suíte com API/banco reais, CI próprio, gravações simultâneas sem duplicidade e JSON dos cenários sem referências circulares. |
| [#8](https://github.com/adrianolcn/IntegraLab/pull/8) | `delivery/08-tooling-dependency-fix` | `delivery/07-real-api-e2e` | Lockfile atualiza somente cross-spawn 7.0.6 → 7.1.2; instalação limpa e auditoria sem vulnerabilidades conhecidas na consulta. |
| [#9](https://github.com/adrianolcn/IntegraLab/pull/9) | `delivery/09-release-plan` | `delivery/08-tooling-dependency-fix` | Documentação da sequência, validações, testes e pendências de publicação; sem alteração de comportamento da aplicação. |

Novas trilhas, OAuth2, HTTP externo e mudanças na política de XP ficam fora desta entrega. Os testes verificam que reenviar uma missão concluída não concede XP novamente; não constituem auditoria de concorrência de toda a gamificação.

## Procedimento de integração aplicado

1. Revisar #1, conferir seus checks e integrar em `main` com **merge commit**.
2. Alterar a base de #2 para `main`, conferir novamente o diff/checks e integrar com merge commit.
3. Repetir para #3 até #9, sempre depois de integrar a entrega anterior.
4. Manter as branches até retargetar os PRs dependentes. Removê-las somente depois que seus dependentes estiverem integrados ou apontando para `main`.

Merge commits preservam a ancestralidade compartilhada. Se optar por squash/rebase, será necessário reorganizar os PRs dependentes antes de continuar; não integrar diffs cumulativos sem revisá-los.

Correções anteriores foram propagadas por merges comuns, sem force-push. A revisão deve considerar o diff de arquivos contra a base atual, não somente a lista de commits históricos.

## Evidências de validação local

Ambiente isolado: Java 17, PostgreSQL 15 temporário na porta 55432 e API na porta 18080. O banco de desenvolvimento não foi usado. O frontend foi instalado em um worktree temporário para evitar permissões incorretas do `node_modules` existente.

| Verificação | Resultado |
|---|---|
| Backend: testes e empacotamento | 37 testes, zero falhas, erros ou testes ignorados |
| Banco novo | Flyway aplicou as migrations até V26 |
| Conteúdo teórico | Validação aprovada |
| Frontend | Lint e build aprovados |
| Playwright com API controlada | 10 cenários aprovados |
| Playwright com API real | Cadastro → aula → quiz → sandbox → missão → sair/entrar → progresso persistido |
| Progresso concorrente | Abertura, conclusão, quiz e sandbox gravados simultaneamente sem duplicar a linha |
| Isolamento | Um aluno não recebe o progresso do outro |
| XP | Reenvio correto de missão concluída retorna zero XP adicional |
| Dependências frontend | Instalação limpa e npm audit sem vulnerabilidades após atualização pontual |

O Node 24 foi usado na preparação inicial. O carregador nativo do Vite falhou no Node 22.13 do CI; o script `dev` passou a usar `--configLoader runner`. Teoria, lint, build e ambas as suítes de navegador passaram também no Node 22.13.

Os checks dos PRs de código #1 a #8 passaram no GitHub após essa correção, incluindo `Learning Integration CI` nas entregas que o adicionam. O loader `runner` é suportado no Vite 8 usado aqui; uma futura atualização para Vite 9 exigirá rever essa escolha, pois o próprio Vite avisa sua descontinuação.

Conferir os checks de cada PR após a última atualização. Resultados locais não substituem checks remotos nem revisão visual/manual com teclado e leitor de tela.

## Como reproduzir

Para backend e validações estáticas, seguir [contributing.md](contributing.md). Para o navegador, seguir o [README do frontend](../frontend/README.md).

`npm run test:e2e` usa API controlada. `npm run test:e2e:integration` usa a API real indicada por `E2E_API_BASE_URL`; o Vite recebe a mesma URL automaticamente. A API deve permitir a origem `http://127.0.0.1:4174` em `APP_CORS_ALLOWED_ORIGINS`.

O teste real cria uma conta com e-mail único em `example.test`. Executar em banco descartável; a conta permanece ao terminar para permitir inspeção do resultado.

## Publicação (etapa futura)

Não é pendência da versão 1.0. A lista abaixo só vale se o responsável decidir hospedar o projeto, o que pode gerar custos.

O [guia Vercel/Render/Neon](deployment-vercel-render-neon.md) descreve o provisionamento. Antes de publicar:

- [x] Integrar as sequências #1–#9 e #11–#20 com checks aprovados.
- [ ] Provisionar Neon e configurar conexão JDBC com SSL e credenciais separadas.
- [ ] Configurar Render com JWT exclusivo, banco, CORS e health check.
- [ ] Configurar Vercel com raiz `frontend` e `VITE_API_BASE_URL` apontando ao backend.
- [ ] Confirmar URLs finais, TLS e abertura direta de rotas da SPA.
- [ ] Conferir Flyway até V30 e executar os smoke tests no ambiente publicado.
- [ ] Definir backup/recuperação, retenção de logs, monitoramento e responsáveis.

Aceite: health check responde, cadastro/login funcionam, sete módulos carregam, aulas/ConceptNotes abrem, quiz e sandbox registram progresso, missão concede XP uma vez e novo login mantém o resultado.

Uma conta real de demo e seus segredos devem ser configurados fora do Git. Autenticação Avançada não depende deste aceite.

### Acesso necessário para publicar

Na verificação de 05/12/2026, as integrações Neon, Vercel e Render estavam disponíveis para instalação/conexão, mas não conectadas nesta sessão. Também não havia credenciais locais, segredos de GitHub Actions ou ambientes de deploy configurados para o repositório. A publicação depende de conectar essas contas ou disponibilizar um mecanismo autenticado equivalente; não há deploy confirmado nesta etapa.
