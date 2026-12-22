import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';

const apiURL = process.env.E2E_API_BASE_URL || 'http://127.0.0.1:8080';

test('student progress survives a real registration, lesson, quiz, sandbox, mission and new login', async ({ page, request }) => {
  const apiErrors: string[] = [];
  page.on('response', response => {
    if (!response.url().startsWith(`${apiURL}/api/`)) return;
    // A fresh account has no lesson progress until its first opened request.
    if (response.status() === 404 && response.url().includes('/theory-progress/me/lessons/')) return;
    if (!response.ok()) apiErrors.push(`${response.status()} ${response.url()}`);
  });
  const email = `learner-${randomUUID()}@example.test`;
  const password = 'IntegrationPassword123!';
  const missionSlug = 'identifique-papel-api';

  expect((await request.get(`${apiURL}/api/health`)).ok()).toBeTruthy();
  const lessonResponse = await request.get(`${apiURL}/api/lessons/44444444-4444-4444-4444-000000000001`);
  expect(lessonResponse.ok()).toBeTruthy();
  const lesson = await lessonResponse.json();
  expect(lesson.relatedMissionSlug).toBe(missionSlug);
  const quiz: { question: string; options: string[] }[] = JSON.parse(lesson.miniQuiz);
  expect(quiz.length).toBeGreaterThan(0);

  await page.goto('/register');
  await page.getByLabel('Nome', { exact: true }).fill('Integration Learner');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Senha').fill(password);
  await page.getByRole('button', { name: 'Cadastrar', exact: true }).click();
  await expect(page).toHaveURL(/\/dashboard$/);
  await page.getByRole('link', { name: 'Estudar Teoria' }).click();
  await expect(page).toHaveURL(new RegExp(`/lessons/${lesson.id}$`));

  const completion = page.waitForResponse(response => response.url().endsWith(`/lessons/${lesson.id}/complete`));
  await page.getByRole('button', { name: 'Marcar como estudada' }).click();
  expect((await completion).ok()).toBeTruthy();
  await expect(page.getByRole('button', { name: 'Aula estudada' })).toBeVisible();

  for (const [index, question] of quiz.entries()) {
    const card = page.getByText(question.question, { exact: true }).locator('..');
    const check = await request.post(`${apiURL}/api/lessons/${lesson.id}/quiz/${index}/check`, { data: { answer: 0 } });
    expect(check.ok()).toBeTruthy();
    const { correctIndex, explanation } = await check.json();
    expect(question).not.toHaveProperty('correctIndex');
    await card.getByRole('button').nth(correctIndex).click();
    const savedQuiz = index === quiz.length - 1
      ? page.waitForResponse(response => response.url().endsWith(`/lessons/${lesson.id}/quiz`))
      : null;
    await card.getByRole('button', { name: 'Verificar resposta' }).click();
    await expect(card.getByText(explanation, { exact: true })).toBeVisible();
    if (savedQuiz) expect((await savedQuiz).ok()).toBeTruthy();
  }

  await page.goto('/dashboard');
  await page.getByRole('link', { name: 'Testar no Sandbox' }).click();
  await expect(page).toHaveURL(new RegExp(`/missions/${missionSlug}#sandbox$`));
  const savedSandbox = page.waitForResponse(response => response.url().endsWith(`/lessons/${lesson.id}/sandbox-used`));
  await page.getByRole('button', { name: 'Executar Requisição' }).click();
  expect((await savedSandbox).ok()).toBeTruthy();
  await expect(page.getByRole('status')).toContainText('200');

  await page.goto('/dashboard');
  await page.getByRole('link', { name: 'Iniciar Missão' }).click();
  await page.getByRole('button', { name: 'Serviço de API', exact: true }).click();
  await page.getByRole('button', { name: 'Submeter Requisição' }).click();
  await expect(page.getByRole('heading', { name: 'Sucesso!' })).toBeVisible();
  await expect(page.getByText('+60 XP Ganho!')).toBeVisible();

  const loggedOut = page.waitForResponse(response => response.url().endsWith('/api/auth/logout'));
  await page.getByRole('button', { name: 'Sair', exact: true }).click();
  expect((await loggedOut).ok()).toBeTruthy();
  await page.goto('/login');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Senha').fill(password);
  await page.getByRole('button', { name: 'Entrar', exact: true }).click();
  await expect(page).toHaveURL(/\/dashboard$/);

  const token = await page.evaluate(() => localStorage.getItem('integralab-token'));
  expect(token).toBeTruthy();
  const headers = { Authorization: `Bearer ${token}` };
  const scenarioResponse = await request.get(`${apiURL}/api/missions/${lesson.relatedMissionId}/scenario`, { headers });
  expect(scenarioResponse.ok()).toBeTruthy();
  const scenario = await scenarioResponse.json();
  expect(scenario.nodes.length).toBeGreaterThan(0);
  expect(scenario.steps.length).toBeGreaterThan(0);
  expect(scenario.nodes[0]).not.toHaveProperty('scenario');
  expect(scenario.steps[0]).not.toHaveProperty('scenario');
  const guidedSteps = await request.get(`${apiURL}/api/missions/${lesson.relatedMissionId}/guided-steps`, { headers });
  expect(guidedSteps.ok()).toBeTruthy();
  expect((await guidedSteps.json()).length).toBeGreaterThan(0);
  const persisted = await request.get(`${apiURL}/api/theory-progress/me/lessons/${lesson.id}`, { headers });
  expect(persisted.ok()).toBeTruthy();
  expect(await persisted.json()).toMatchObject({
    lessonId: lesson.id, quizPassed: true, quizScore: quiz.length,
    completedAt: expect.any(String), sandboxUsedAt: expect.any(String),
  });

  const me = await request.get(`${apiURL}/api/me`, { headers });
  expect(me.ok()).toBeTruthy();
  expect(await me.json()).toMatchObject({ email, totalXp: 60 });

  // A repeated correct answer must not award the same mission XP again.
  const repeat = await request.post(`${apiURL}/api/missions/${lesson.relatedMissionId}/attempts`, {
    headers, data: { answer: 'api_service' },
  });
  expect(repeat.ok()).toBeTruthy();
  expect(await repeat.json()).toMatchObject({ correct: true, xpEarned: 0, userTotalXp: 60 });

  await page.goto('/jornada');
  const firstModule = page.getByRole('listitem').first();
  await expect(firstModule).toContainText('Concluído');
  await expect(firstModule.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '100');
  expect(apiErrors).toEqual([]);
});
