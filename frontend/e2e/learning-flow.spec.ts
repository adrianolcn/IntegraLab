import { expect, test, type Page } from '@playwright/test';

const user = {
  id: 'user-1',
  name: 'Ana',
  email: 'ana@example.test',
  role: 'STUDENT',
  totalXp: 0,
  level: 1,
};

const track = {
  id: 'track-http',
  title: 'Fundamentos de APIs HTTP',
  slug: 'fundamentos-apis-http',
  description: 'Aprenda o ciclo de uma requisição HTTP.',
  status: 'AVAILABLE',
};

const modules = [
  {
    id: 'module-api',
    trackId: track.id,
    title: 'O que é uma API?',
    slug: 'o-que-e-uma-api',
    description: 'Conheça o contrato entre cliente e servidor.',
    status: 'AVAILABLE',
  },
  {
    id: 'module-cycle',
    trackId: track.id,
    title: 'Request e Response',
    slug: 'request-e-response',
    description: 'Acompanhe a troca de mensagens HTTP.',
    status: 'AVAILABLE',
  },
];

const mission = {
  id: 'mission-api',
  moduleId: modules[0].id,
  title: 'Identifique o papel da API',
  slug: 'identifique-papel-api',
  description: 'Escolha o componente que intermedeia a comunicação.',
  objective: 'Identifique o papel da API no fluxo.',
  difficulty: 'BEGINNER',
  xpReward: 60,
  status: 'AVAILABLE',
  missionType: 'TEXT_ANSWER',
  validationStrategy: 'EXACT_NORMALIZED',
};

const lesson = {
  id: 'lesson-api',
  moduleId: modules[0].id,
  title: 'O que é uma API?',
  summary: 'Uma API define como sistemas trocam informações.',
  content: 'A API recebe a requisição do cliente e retorna uma resposta.',
  keyConcepts: 'API, cliente, servidor',
  commonMistakes: 'Confundir uma API com o banco de dados.',
  practicalExample: 'Um aplicativo consulta produtos através de uma API.',
  requestExample: 'GET /products',
  responseExample: '{"products":[]}',
  relatedConcepts: 'HTTP, endpoint',
  beforeMission: 'Agora aplique o conceito na missão.',
  orderIndex: 1,
  readingTimeMinutes: 5,
  relatedMissionId: mission.id,
  relatedMissionSlug: mission.slug,
  relatedMissionTitle: mission.title,
};

const scenario = {
  id: 'scenario-api',
  missionId: mission.id,
  title: 'Consulta ao catálogo',
  description: 'O aplicativo consulta a API de produtos.',
  initialRequestJson: '{"method":"GET","path":"/products"}',
  simulatedResponseJson: '{"status":200,"body":{"products":[]}}',
  explanation: 'A API processa a chamada e devolve o resultado.',
  nodes: [
    { nodeKey: 'client', label: 'Cliente', nodeType: 'CLIENT', description: 'Inicia a chamada.' },
    { nodeKey: 'api', label: 'API', nodeType: 'SERVICE', description: 'Processa a chamada.' },
  ],
  steps: [
    {
      fromNodeKey: 'client',
      toNodeKey: 'api',
      stepType: 'REQUEST',
      status: 'SUCCESS',
      method: 'GET',
      path: '/products',
      statusCode: 200,
      logMessage: 'O cliente envia a requisição.',
      orderIndex: 1,
    },
  ],
};

async function mockApi(page: Page) {
  await page.route('**/api/**', async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    const method = request.method();
    let body: unknown;
    let status = 200;

    if (path === '/api/auth/login' && method === 'POST') {
      body = { token: 'e2e-token', user };
    } else if (path === '/api/me' && method === 'GET') {
      body = user;
    } else if (path === `/api/tracks/slug/${track.slug}` || path === `/api/tracks/${track.id}`) {
      body = track;
    } else if (path === `/api/tracks/${track.id}/modules`) {
      body = modules;
    } else if (path === `/api/modules/${modules[0].id}`) {
      body = modules[0];
    } else if (path === `/api/modules/${modules[1].id}`) {
      body = modules[1];
    } else if (path === `/api/modules/${modules[0].id}/missions`) {
      body = [mission];
    } else if (path === `/api/modules/${modules[1].id}/missions`) {
      body = [];
    } else if (path === `/api/modules/${modules[0].id}/lessons`) {
      body = [lesson];
    } else if (path === `/api/modules/${modules[1].id}/lessons`) {
      body = [];
    } else if (path === `/api/lessons/${lesson.id}`) {
      body = lesson;
    } else if (path === `/api/missions/slug/${mission.slug}`) {
      body = mission;
    } else if (path === `/api/missions/${mission.id}/access`) {
      body = { missionId: mission.id, missionSlug: mission.slug, accessStatus: 'AVAILABLE' };
    } else if (path === `/api/missions/${mission.id}/scenario`) {
      body = scenario;
    } else if (path === `/api/missions/${mission.id}/guided-steps`) {
      body = [];
    } else if (path === `/api/theory-progress/me/lessons/${lesson.id}`) {
      body = {
        id: 'progress-1', lessonId: lesson.id, openedAt: '2026-01-01T00:00:00',
        completedAt: null, quizAttemptedAt: null, quizScore: 0, quizTotal: 0,
        quizPassed: false, sandboxUsedAt: null,
      };
    } else if (path === '/api/theory-progress/me') {
      body = [];
    } else if (path === `/api/missions/${mission.id}/attempts` && method === 'POST') {
      body = {
        correct: true,
        feedback: 'Correto. A API coordena a comunicação entre o cliente e os dados.',
        whatWasCorrect: ['Você identificou a função da API.'],
        idealAnswer: 'Serviço de API',
        xpEarned: mission.xpReward,
        userTotalXp: mission.xpReward,
        userLevel: 1,
      };
    } else {
      status = 404;
      body = { message: `Unhandled E2E API request: ${method} ${path}` };
    }

    await route.fulfill({
      status,
      contentType: 'application/json',
      body: JSON.stringify(body),
    });
  });
}

test('journey shows modules from the catalog instead of placeholder stages', async ({ page }) => {
  await mockApi(page);
  await page.goto('/jornada');

  await expect(page.getByRole('heading', { name: 'O que é uma API?' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Request e Response' })).toBeVisible();
  await expect(page.getByRole('listitem')).toHaveCount(2);
  await expect(page.getByRole('heading', { name: /Módulo 14/ })).toHaveCount(0);
  await expect(page.getByRole('link', { name: 'Abrir módulo' }).first())
    .toHaveAttribute('href', '/tracks/fundamentos-apis-http#o-que-e-uma-api');
});

test('mobile navigation opens with accessible controls and closes after navigation', async ({ page }) => {
  await mockApi(page);
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/');

  const menuButton = page.getByRole('button', { name: 'Abrir menu' });
  await expect(menuButton).toHaveAttribute('aria-expanded', 'false');
  await menuButton.click();
  await expect(page.getByRole('button', { name: 'Fechar menu' })).toHaveAttribute('aria-expanded', 'true');
  const darkThemeButton = page.getByRole('button', { name: 'Tema escuro' });
  await darkThemeButton.click();
  await expect(darkThemeButton).toHaveAttribute('aria-pressed', 'true');

  const mobileNavigation = page.locator('#mobile-primary-navigation');
  await mobileNavigation.getByRole('link', { name: 'Jornada' }).click();
  await expect(page).toHaveURL(/\/jornada$/);
  await expect(page.getByRole('button', { name: 'Abrir menu' })).toHaveAttribute('aria-expanded', 'false');
  await page.getByRole('button', { name: 'Abrir menu' }).click();
  await expect(page.locator('#mobile-primary-navigation').getByRole('link', { name: 'Jornada' }))
    .toHaveAttribute('aria-current', 'page');
});

test('student can sign in, follow the recommendation, and submit a mission', async ({ page }) => {
  await mockApi(page);
  await page.goto('/login');

  await page.getByLabel('Email').fill(user.email);
  await page.getByLabel('Senha').fill('valid-password');
  await page.getByRole('button', { name: 'Entrar' }).click();

  await expect(page).toHaveURL(/\/dashboard$/);
  await expect(page.getByRole('heading', { name: lesson.title })).toBeVisible();
  await page.getByRole('link', { name: 'Estudar Teoria' }).click();
  await expect(page).toHaveURL(new RegExp(`/lessons/${lesson.id}$`));
  await expect(page.getByRole('heading', { name: lesson.title }).first()).toBeVisible();

  await page.getByRole('link', { name: 'Ir para a missão prática' }).click();
  await expect(page).toHaveURL(new RegExp(`/missions/${mission.slug}$`));
  await page.getByLabel('Comando do Terminal / Resposta da Missão:').fill('api_contract');
  await page.getByRole('button', { name: 'Submeter Requisição' }).click();

  await expect(page.getByRole('heading', { name: 'Sucesso!' })).toBeVisible();
  await expect(page.getByText('+60 XP Ganho!')).toBeVisible();
});

test('registration fields expose their translated labels', async ({ page }) => {
  await mockApi(page);
  await page.goto('/register');

  await expect(page.getByLabel('Nome')).toBeVisible();
  await expect(page.getByLabel('Email')).toBeVisible();
  await expect(page.getByLabel('Senha')).toBeVisible();
});
