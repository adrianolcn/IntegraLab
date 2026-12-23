import { useCallback, useEffect, useState } from 'react';
import { Check, Circle, LoaderCircle, LockKeyhole, RotateCw } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../contexts/AuthContext';
import { api, type LearningModule, type Mission, type TheoryLesson, type TheoryProgress } from '../lib/api';

type ModuleStatus = 'AVAILABLE' | 'IN_PROGRESS' | 'COMPLETED' | 'LOCKED';

interface JourneyModule {
  module: LearningModule;
  lessons: TheoryLesson[];
  missions: Mission[];
  status: ModuleStatus;
  completedSteps: number;
  totalSteps: number;
}

export default function LearningJourney() {
  const { t, i18n } = useTranslation();
  const { user } = useAuth();
  const [modules, setModules] = useState<JourneyModule[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  const loadJourney = useCallback(async (signal: AbortSignal) => {
    setIsLoading(true);
    setLoadError(false);

    try {
      const track = await api.getTrackBySlug('fundamentos-apis-http');
      const [trackModules, theoryProgress] = await Promise.all([
        api.getModulesByTrackId(track.id),
        user ? api.getMyTheoryProgress() : Promise.resolve([] as TheoryProgress[]),
      ]);
      const progressByLesson = new Map(theoryProgress.map((progress) => [progress.lessonId, progress]));

      const journeyModules = await Promise.all(trackModules.map(async (module) => {
        const [lessons, missions] = await Promise.all([
          api.getTheoryLessonsByModuleId(module.id),
          api.getMissionsByModuleId(module.id),
        ]);
        const missionAccess = user
          ? await Promise.all(missions.map((mission) => api.getMissionAccess(mission.id)))
          : [];
        const completedLessons = lessons.filter((lesson) => progressByLesson.get(lesson.id)?.completedAt).length;
        const completedMissions = missionAccess.filter((access) => access.accessStatus === 'COMPLETED').length;
        const totalSteps = lessons.length + missions.length;
        const completedSteps = completedLessons + completedMissions;
        const hasStarted = lessons.some((lesson) => {
          const progress = progressByLesson.get(lesson.id);
          return Boolean(progress?.openedAt || progress?.completedAt || progress?.quizAttemptedAt);
        }) || completedMissions > 0;

        let status: ModuleStatus = 'AVAILABLE';
        if (module.status.toUpperCase() === 'LOCKED') status = 'LOCKED';
        else if (totalSteps > 0 && completedSteps === totalSteps) status = 'COMPLETED';
        else if (hasStarted) status = 'IN_PROGRESS';

        return { module, lessons, missions, status, completedSteps, totalSteps };
      }));

      if (!signal.aborted) setModules(journeyModules);
    } catch (error) {
      if (!signal.aborted) {
        console.error('Failed to load the learning journey', error);
        setLoadError(true);
      }
    } finally {
      if (!signal.aborted) setIsLoading(false);
    }
  }, [user]);

  useEffect(() => {
    const controller = new AbortController();
    void loadJourney(controller.signal);
    return () => controller.abort();
  }, [loadJourney, reloadKey, i18n.language]);

  const statusLabel = (status: ModuleStatus) => {
    switch (status) {
      case 'COMPLETED': return t('journey.completed', 'Concluído');
      case 'IN_PROGRESS': return t('journey.in_progress', 'Em andamento');
      case 'LOCKED': return t('journey.locked', 'Bloqueado');
      default: return t('journey.available', 'Disponível');
    }
  };

  return (
    <div className="relative min-h-screen text-textMain px-4 py-12 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-5xl">
        <header className="mb-10 rounded-3xl glass-panel-elevated p-6 text-center sm:p-10">
          <h1 className="text-3xl font-extrabold tracking-tight text-primary-700 dark:text-primary-300 sm:text-5xl">
            {t('journey.title')}
          </h1>
          <p className="mx-auto mt-4 max-w-3xl text-base leading-relaxed text-textMuted sm:text-xl">
            {t('journey.subtitle')}
          </p>
          {!user && (
            <p className="mt-5 text-sm font-medium text-textMuted">
              {t('journey.sign_in_progress', 'Entre na sua conta para acompanhar o que já concluiu.')}
            </p>
          )}
        </header>

        {isLoading ? (
          <div className="flex items-center justify-center gap-3 py-16 text-textMuted" role="status">
            <LoaderCircle className="h-5 w-5 animate-spin" aria-hidden="true" />
            <span>{t('journey.loading', 'Carregando sua jornada...')}</span>
          </div>
        ) : loadError ? (
          <div className="rounded-2xl border border-red-300 bg-red-50 p-6 text-center dark:border-red-900 dark:bg-red-950/30" role="alert">
            <p className="font-semibold text-red-800 dark:text-red-200">
              {t('journey.load_error', 'Não foi possível carregar a jornada.')}
            </p>
            <button
              type="button"
              onClick={() => setReloadKey((value) => value + 1)}
              className="mt-4 inline-flex min-h-11 items-center justify-center gap-2 rounded-xl bg-primary-600 px-5 py-2 font-bold text-white hover:bg-primary-500 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500"
            >
              <RotateCw className="h-4 w-4" aria-hidden="true" />
              {t('journey.retry', 'Tentar novamente')}
            </button>
          </div>
        ) : modules.length === 0 ? (
          <p className="rounded-2xl glass-panel p-8 text-center text-textMuted">
            {t('journey.empty', 'Ainda não há módulos disponíveis nesta trilha.')}
          </p>
        ) : (
          <ol className="space-y-5" aria-label={t('journey.modules_label', 'Módulos da trilha Fundamentos de APIs HTTP')}>
            {modules.map(({ module, lessons, missions, status, completedSteps, totalSteps }, index) => {
              const locked = status === 'LOCKED';
              const progressPercent = totalSteps > 0 ? Math.round((completedSteps / totalSteps) * 100) : 0;
              const destination = `/tracks/fundamentos-apis-http#${module.slug}`;

              return (
                <li key={module.id} className="rounded-2xl border border-borderSubtle bg-white/90 p-5 shadow-sm dark:bg-surface/80 sm:p-7">
                  <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                    <div className="flex min-w-0 items-start gap-4">
                      <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full border border-primary-200 bg-primary-50 text-primary-700 dark:border-primary-800 dark:bg-primary-950/50 dark:text-primary-300" aria-hidden="true">
                        {status === 'COMPLETED' ? <Check className="h-5 w-5" /> : locked ? <LockKeyhole className="h-4 w-4" /> : status === 'IN_PROGRESS' ? <LoaderCircle className="h-4 w-4" /> : <Circle className="h-4 w-4" />}
                      </span>
                      <div className="min-w-0">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="text-xs font-bold uppercase tracking-wider text-textMuted">
                            {t('journey.module_number', { number: index + 1, defaultValue: `Módulo ${index + 1}` })}
                          </span>
                          <span className="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-semibold text-slate-700 dark:bg-slate-800 dark:text-slate-200">
                            {statusLabel(status)}
                          </span>
                        </div>
                        <h2 className="mt-2 break-words text-xl font-bold text-textMain sm:text-2xl">{module.title}</h2>
                        <p className="mt-2 text-sm leading-relaxed text-textMuted sm:text-base">{module.description}</p>
                        <p className="mt-3 text-sm text-textMuted">
                          {t('journey.step_count', { completed: completedSteps, total: totalSteps, defaultValue: `${completedSteps} de ${totalSteps} etapas concluídas` })}
                          {' · '}{lessons.length} {t('journey.lessons', { count: lessons.length })}
                          {' · '}{missions.length} {t('journey.missions', { count: missions.length })}
                        </p>
                        {user && totalSteps > 0 && (
                          <div className="mt-3 h-2 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-700" role="progressbar" aria-label={t('journey.module_progress', 'Progresso do módulo')} aria-valuemin={0} aria-valuemax={100} aria-valuenow={progressPercent}>
                            <div className="h-full rounded-full bg-primary-600 transition-[width]" style={{ width: `${progressPercent}%` }} />
                          </div>
                        )}
                      </div>
                    </div>
                    {!locked && (
                      <Link
                        to={destination}
                        className="inline-flex min-h-11 shrink-0 items-center justify-center rounded-xl bg-primary-600 px-5 py-2 font-bold text-white transition-colors hover:bg-primary-500 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500"
                      >
                        {status === 'COMPLETED'
                          ? t('journey.review_module', 'Revisar módulo')
                          : status === 'IN_PROGRESS'
                            ? t('journey.continue_module', 'Continuar módulo')
                            : t('journey.open_module', 'Abrir módulo')}
                      </Link>
                    )}
                  </div>
                </li>
              );
            })}
          </ol>
        )}
      </div>
    </div>
  );
}
