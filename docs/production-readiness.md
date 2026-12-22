# Critérios de prontidão para produção

Este documento registra o que a entrega de hardening cobre e o que precisa ser configurado e verificado no ambiente de hospedagem antes de anunciar o IntegraLab como disponível para alunos.

## Estado desta entrega

Os PRs de hardening estão organizados em sequência para revisão e integração:

1. Integridade do quiz e conteúdo disponível na interface.
2. Concorrência de tentativas, XP e badges.
3. Segurança de sessão, troca e recuperação de senha e verificação de e-mail.
4. Health checks, logs correlacionáveis, backup/restore e smoke de carga limitado.
5. Jornada HTTP completa e qualidade em navegadores.
6. Este checklist de publicação e aceite.

Verifique os checks e o estado de integração de cada PR no GitHub. Branches ou checks verdes não significam que os serviços externos foram provisionados.

## Configuração obrigatória do ambiente

- Use PostgreSQL gerenciado com TLS, credenciais próprias por ambiente e acesso de rede restrito. Não reutilize credenciais locais ou de teste.
- Defina `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` como segredos/variáveis do provedor.
- Gere um `JWT_SECRET` aleatório com pelo menos 32 bytes e configure-o fora do repositório. Nunca use o valor de exemplo em produção.
- Configure `APP_CORS_ALLOWED_ORIGINS` somente com a origem HTTPS final do frontend.
- Configure `VITE_API_BASE_URL` no build do frontend com a URL HTTPS final da API; valores Vite são públicos e não podem conter segredos.
- Para recuperação e verificação de conta, configure SMTP com `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` e `SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=true`, além de TLS/STARTTLS conforme o provedor. Configure `APP_MAIL_ENABLED=true`, `APP_MAIL_FROM` com remetente autorizado e `APP_FRONTEND_URL` com a origem HTTPS final. Teste entrega, domínio/remetente, links e expiração antes de habilitar o fluxo para usuários.
- Não habilite envio de e-mail até que SMTP esteja configurado. Os endpoints informam indisponibilidade quando o serviço está desativado; na verificação de conta, uma falha de envio é informada ao aluno. A recuperação de senha é processada em segundo plano e responde sempre da mesma forma; acompanhe nos logs `Password reset request failed` e `Password reset request discarded` para detectar problemas de SMTP.
- Configure proxies e encaminhamento de IP conforme a infraestrutura. O limitador de requisições atual é local a cada instância e usa o endereço remoto observado pela aplicação; ele não compartilha quotas entre réplicas.

## Banco, backup e recuperação

- Confirme que Flyway aplicou todas as migrations até a versão mais recente da branch integrada.
- Agende backups em armazenamento separado do banco, com criptografia em repouso e em trânsito, retenção aprovada e acesso restrito.
- Defina responsáveis e objetivos de recuperação (RPO/RTO) adequados ao uso esperado.
- Faça uma restauração periódica em uma instância descartável e valide migrations, tabelas e dados necessários antes de considerar o backup recuperável.
- Nunca execute a verificação de restauração contra a base de produção: o procedimento cria e remove uma base de teste própria.

## Saúde, logs e alertas

- Use `/api/health` como readiness: ele verifica a conexão com o banco e retorna indisponibilidade quando a dependência falha.
- Use `/api/health/live` como liveness: ele indica se o processo está respondendo, sem afirmar que o banco está disponível.
- Preserve o identificador `X-Request-ID` nos logs e nas respostas para facilitar investigação. O filtro registra método, caminho sem query string, status e duração, sem corpos ou credenciais.
- Configure no provedor retenção, acesso e alertas para falhas de readiness, erros 5xx, saturação de conexões e latência. Os limites de alerta e responsáveis operacionais precisam ser definidos pelo operador do ambiente.
- O smoke de carga incluído é limitado e destinado a ambiente controlado. Não o execute contra terceiros nem como teste de estresse de produção.

## Aceite funcional no ambiente publicado

Execute e registre os resultados usando as URLs finais, após o deploy:

1. TLS válido, origem permitida, abertura direta das rotas da SPA e carregamento da interface em português e inglês.
2. Readiness fica saudável após o banco conectar; liveness responde independentemente do estado do banco.
3. Cadastro, login, logout, expiração/invalidação de sessão, alteração de senha, recuperação de senha e verificação de e-mail funcionam nos fluxos esperados. Tokens de recuperação/verificação são de uso único e não aparecem em logs.
4. Os sete módulos carregam aulas, quizzes, sandbox e missões. O servidor calcula a nota do quiz com base nas respostas armazenadas.
5. Tentativas concorrentes não duplicam XP ou badge; reenvio de missão concluída não concede XP novamente.
6. Dados do aluno persistem após sair e entrar novamente, e não ficam visíveis para outra conta.
7. Um backup é restaurado em ambiente descartável e os checks básicos pós-restauração passam.
8. Alertas e procedimento de recuperação têm responsável identificado.

Registre data, versão/commit, ambiente, resultado e responsável por cada item. Não inclua senhas, tokens ou dados pessoais no registro.

## Revisão manual antes de abrir para alunos

- Navegue com teclado, sem mouse, por login, cadastro, recuperação de conta, trilha, quiz, sandbox e missão; confirme foco visível, ordem coerente e ausência de armadilhas de teclado.
- Use leitor de tela para conferir nomes, estados e feedback de formulários, diálogos, quizzes e navegação.
- Revise contraste nos temas claro e escuro, zoom/reflow e conteúdo em larguras móveis.
- Valide fluxos em Safari/iOS e outros dispositivos reais que façam parte do público-alvo. WebKit automatizado não substitui dispositivos Apple.
- Peça revisão pedagógica humana dos sete módulos nos dois idiomas: precisão técnica, clareza, gabaritos, feedback e relação entre teoria e missão. Registre problemas e resoluções.

## Fora do aceite desta entrega

Provisionamento de hospedagem e domínio, contas externas, SMTP, segredos, dados de demonstração, alertas, política operacional de backup/retensão e revisão com usuários dependem do operador e das contas de serviço. OAuth2, refresh tokens, chamadas HTTP externas, GraphQL, gRPC e ranking social são expansões futuras, não requisitos para o aceite da trilha HTTP atual.
