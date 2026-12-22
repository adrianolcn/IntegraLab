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

async function mockApi(page: Page, options: {
  studied?: boolean;
  simulationStatus?: number;
  simulationUnavailable?: boolean;
  progressUnavailable?: boolean;
} = {}) {
  const calls = { sandboxWrites: 0, simulations: 0 };
  const progress = {
    id: 'progress-1', lessonId: lesson.id, openedAt: '2026-01-01T00:00:00',
    completedAt: options.studied ? '2026-01-01T00:01:00' : null,
    quizAttemptedAt: null, quizScore: 0, quizTotal: 0,
    quizPassed: false, sandboxUsedAt: null as string | null,
  };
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
      body = progress;
    } else if (path === '/api/badges/me') {
      body = [];
    } else if (path === '/api/theory-progress/me') {
      body = options.studied ? [progress] : [];
    } else if (path === `/api/theory-progress/lessons/${lesson.id}/sandbox-used` && method === 'POST') {
      calls.sandboxWrites++;
      if (options.progressUnavailable) {
        status = 503;
        body = { message: 'Progress temporarily unavailable' };
      } else {
        progress.sandboxUsedAt = '2026-01-01T00:02:00';
        body = progress;
      }
    } else if (path === '/api/sandbox/http/request' && method === 'POST') {
      calls.simulations++;
      if (options.simulationUnavailable) return route.abort('failed');
      body = {
        statusCode: options.simulationStatus ?? 200,
        statusText: options.simulationStatus === 401 ? 'Unauthorized' : 'OK',
        responseBody: {}, logs: [], hints: [],
      };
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
  return calls;
}

async function signIn(page: Page) {
  await page.goto('/login');
  await page.getByLabel('Email').fill(user.email);
  await page.getByLabel('Senha').fill('valid-password');
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).toHaveURL(/\/dashboard$/);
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

test('dashboard lists earned badges and explains how to earn the first one', async ({ page }) => {
  await mockApi(page);
  await signIn(page);
  const badges = page.getByRole('region', { name: 'Conquistas' });
  await expect(badges.getByText('Conclua sua primeira missão para ganhar uma conquista.')).toBeVisible();

  await page.route('**/api/badges/me', route => route.fulfill({ json: [
    { id: 'badge-1', name: 'Primeira Requisição', description: 'Você fez sua primeira requisição com sucesso!', icon: 'sparkles' },
    { id: 'badge-2', name: 'Conquista futura', description: 'Ícone ainda desconhecido.', icon: 'other' },
  ] }));
  await page.reload();
  await expect(badges.getByRole('listitem')).toHaveCount(2);
  await expect(badges.getByText('Primeira Requisição', { exact: true })).toBeVisible();

  await page.route('**/api/badges/me', route => route.fulfill({ status: 503, json: {} }));
  await page.reload();
  await expect(badges.getByRole('alert')).toHaveText('Não foi possível carregar suas conquistas.');
  await expect(page.getByRole('link', { name: 'Estudar Teoria' })).toBeVisible();
});

test('registration fields expose their translated labels', async ({ page }) => {
  await mockApi(page);
  await page.goto('/register');

  await expect(page.getByLabel('Nome')).toBeVisible();
  await expect(page.getByLabel('Email')).toBeVisible();
  await expect(page.getByLabel('Senha')).toBeVisible();
});

for (const statusCode of [200, 401]) {
  test(`sandbox execution with simulated ${statusCode} advances the dashboard recommendation`, async ({ page }) => {
    const calls = await mockApi(page, { studied: true, simulationStatus: statusCode });
    await signIn(page);
    await page.getByRole('link', { name: 'Testar no Sandbox' }).click();
    await expect(page).toHaveURL(new RegExp(`/missions/${mission.slug}#sandbox$`));
    await expect(page.getByRole('heading', { name: mission.title })).toBeVisible();
    expect(calls.sandboxWrites).toBe(0);

    await page.getByRole('button', { name: 'Executar Requisição' }).click();
    await expect(page.getByRole('status')).toContainText(String(statusCode));
    await expect.poll(() => calls.sandboxWrites).toBe(1);

    await page.goto('/dashboard');
    await expect(page.getByRole('link', { name: 'Iniciar Missão' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Testar no Sandbox' })).toHaveCount(0);
  });
}

test('opening the sandbox from a lesson does not record practice', async ({ page }) => {
  const calls = await mockApi(page);
  await signIn(page);
  await page.getByRole('link', { name: 'Estudar Teoria' }).click();
  await page.getByRole('link', { name: 'Testar no Sandbox' }).click();
  await expect(page.getByRole('heading', { name: mission.title })).toBeVisible();
  await page.goto('/dashboard');
  expect(calls.sandboxWrites).toBe(0);
});

for (const failure of ['invalid-json', 'network', 'progress'] as const) {
  test(`sandbox ${failure} failure keeps the next step pending`, async ({ page }) => {
    const calls = await mockApi(page, {
      studied: true,
      simulationUnavailable: failure === 'network',
      progressUnavailable: failure === 'progress',
    });
    await signIn(page);
    await page.getByRole('link', { name: 'Testar no Sandbox' }).click();
    await expect(page.getByRole('heading', { name: mission.title })).toBeVisible();
    if (failure === 'invalid-json') await page.getByLabel('Corpo (JSON)').fill('{invalid');
    await page.getByRole('button', { name: 'Executar Requisição' }).click();
    await expect(page.getByRole('status')).toContainText(
      failure === 'invalid-json' ? '400' : failure === 'network' ? '500' : '200',
    );
    if (failure === 'progress') await expect.poll(() => calls.sandboxWrites).toBe(1);

    await page.goto('/dashboard');
    await expect(page.getByRole('link', { name: 'Testar no Sandbox' })).toBeVisible();
    expect(calls.sandboxWrites).toBe(failure === 'progress' ? 1 : 0);
    expect(calls.simulations).toBe(failure === 'invalid-json' ? 0 : 1);
  });
}

test('Requestia only links to the implemented HTTP track', async ({ page }) => {
  await mockApi(page);
  await page.goto('/requestia');
  await expect(page.getByRole('link', { name: /Vale HTTP/ })).toHaveAttribute('href', '/tracks/fundamentos-apis-http');
  for (const name of ['Cidade REST', 'Torre da Autenticação', 'Observatório dos Logs']) {
    await expect(page.getByRole('link', { name: new RegExp(name) })).toHaveCount(0);
    await expect(page.getByRole('button', { name: `${name}: Em breve` })).toBeVisible();
  }
});

test('quiz sends selected answers and only confirms saving after API success', async ({ page }) => {
  await mockApi(page);
  await page.route('**/api/lessons/lesson-api', route => route.fulfill({ json: {
    ...lesson,
    miniQuiz: JSON.stringify([{ question: 'Escolha B', options: ['A', 'B'] }]),
  } }));
  let checks = 0;
  await page.route('**/api/lessons/lesson-api/quiz/0/check', async route => {
    expect(route.request().postDataJSON()).toEqual({ answer: 1 });
    checks++;
    await route.fulfill(checks === 1
      ? { status: 503, json: { message: 'Temporarily unavailable' } }
      : { json: { correct: true, correctIndex: 1, explanation: 'B está correta.' } });
  });
  let saves = 0;
  await page.route('**/api/theory-progress/lessons/lesson-api/quiz', async route => {
    expect(route.request().postDataJSON()).toEqual({ answers: [1] });
    saves++;
    await route.fulfill({ status: saves === 1 ? 503 : 200, json: {
      lessonId: lesson.id, quizScore: 1, quizTotal: 1, quizPassed: true,
    } });
  });
  await signIn(page);
  await page.getByRole('link', { name: 'Estudar Teoria' }).click();
  await page.getByRole('button', { name: 'B', exact: true }).click();
  await page.getByRole('button', { name: 'Verificar resposta' }).click();
  await expect(page.getByRole('alert')).toContainText('Erro ao verificar. Tente novamente.');
  await expect(page.getByText('B está correta.')).toHaveCount(0);
  await page.getByRole('button', { name: 'Verificar resposta' }).click();
  await expect(page.getByText('B está correta.')).toBeVisible();
  await expect(page.getByText('Você acertou 1 de 1 perguntas.')).toBeVisible();
  await expect(page.getByRole('alert')).toContainText('Não foi possível salvar seu progresso.');
  await expect(page.getByText('Progresso salvo', { exact: true })).toHaveCount(0);
  await page.getByRole('button', { name: 'Tentar novamente' }).click();
  await expect(page.getByText('Progresso salvo', { exact: true })).toBeVisible();
});

test('rejected session is cleared and returns the student to sign in', async ({ page }) => {
  await mockApi(page);
  await signIn(page);
  await page.route('**/api/theory-progress/me', route => route.fulfill({ status: 401, json: { code: 'UNAUTHENTICATED', message: 'Sign in to continue' } }));
  await page.getByRole('link', { name: 'Jornada', exact: true }).click();
  await expect.poll(() => page.evaluate(() => localStorage.getItem('integralab-token'))).toBeNull();
  await page.goto('/dashboard');
  await expect(page).toHaveURL(/\/login$/);
});

test('temporary API failure keeps the session and offers recovery', async ({ page }) => {
  await mockApi(page);
  await signIn(page);
  let failed = true;
  await page.route('**/api/theory-progress/me', route => route.fulfill({ status: failed ? 503 : 200, json: failed ? { message: 'Temporarily unavailable' } : [] }));
  await page.getByRole('link', { name: 'Jornada', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Não foi possível carregar a jornada.');
  expect(await page.evaluate(() => localStorage.getItem('integralab-token'))).toBe('e2e-token');
  failed = false;
  await page.getByRole('button', { name: 'Tentar novamente' }).click();
  await expect(page.getByRole('heading', { name: lesson.title })).toBeVisible();
});

test('password recovery shows an actionable error when email is unavailable', async ({ page }) => {
  await mockApi(page);
  await page.route('**/api/auth/forgot-password', route => route.fulfill({ status: 503, json: { code: 'REQUEST_UNAVAILABLE' } }));
  await page.goto('/login');
  await page.getByRole('link', { name: 'Esqueci minha senha' }).click();
  await expect(page.getByRole('heading', { name: 'Esqueci minha senha' })).toBeVisible();
  await page.getByLabel('Email').fill('ana@example.test');
  await page.getByRole('button', { name: 'Enviar', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Não foi possível enviar o e-mail agora.');
});

for (const locale of ['pt', 'en']) {
  for (const theme of ['light', 'dark']) {
    for (const width of [390, 1280]) {
      test(`core pages expose labels, keyboard focus and fit ${width}px in ${locale}/${theme}`, async ({ page }) => {
        await mockApi(page);
        await page.setViewportSize({ width, height: 900 });
        await page.addInitScript(({ locale, theme }) => {
          localStorage.setItem('integralab_locale', locale);
          localStorage.setItem('integralab_theme', theme);
        }, { locale, theme });
        for (const path of ['/login', '/register', '/forgot-password', '/requestia', '/jornada']) {
          await page.goto(path);
          await expect(page.locator('main').getByRole('heading').first()).toBeVisible();
          await expect(page.locator('html')).toHaveAttribute('lang', locale === 'pt' ? 'pt-BR' : 'en');
          await expect.poll(() => page.evaluate(() => document.documentElement.classList.contains('dark'))).toBe(theme === 'dark');
          expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
          for (const input of await page.locator('main input:visible').all()) {
            const id = await input.getAttribute('id');
            expect(id).toBeTruthy();
            await expect(page.locator(`label[for="${id}"]`)).toBeVisible();
          }
          await page.keyboard.press('Tab');
          expect(await page.evaluate(() => document.activeElement?.tagName)).not.toBe('BODY');
        }
      });
    }
  }
}
