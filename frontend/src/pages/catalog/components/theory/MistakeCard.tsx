import { useTranslation } from 'react-i18next';

interface Mistake {
  mistake: string;
  reason: string;
  correction: string;
}

interface MistakeCardProps {
  mistakesJson: string;
}

export default function MistakeCard({ mistakesJson }: MistakeCardProps) {
  const { t } = useTranslation();
  
  let mistakes: Mistake[] = [];
  try {
    mistakes = JSON.parse(mistakesJson);
  } catch (e) {
    console.error("Failed to parse mistakes", e);
    return null;
  }

  if (!Array.isArray(mistakes) || mistakes.length === 0) return null;

  const rows = Array.from({ length: Math.ceil(mistakes.length / 2) }, (_, index) =>
    mistakes.slice(index * 2, index * 2 + 2)
  );

  return (
    <div className="mb-12">
      <h3 className="text-2xl font-bold text-rose-600 dark:text-rose-400 mb-6 flex items-center">
        <svg className="w-6 h-6 mr-2" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" /></svg>
        {t('lesson.commonMistakesDetailed', 'Erros Comuns (e como evitá-los)')}
      </h3>
      <div className="grid grid-cols-1 gap-4 md:auto-rows-fr">
        {rows.map((row, rowIndex) => (
          <div key={rowIndex} className="grid grid-cols-1 gap-4 md:grid-cols-2 md:gap-y-0 md:grid-rows-[auto_auto_1fr_auto]">
            {row.map((m, itemIndex) => (
              <article key={`${m.mistake}-${itemIndex}`} className="overflow-hidden rounded-xl border border-rose-200 bg-white shadow-sm dark:border-rose-900/50 dark:bg-slate-800 md:row-span-4 md:grid md:[grid-template-rows:subgrid]">
                <header className="flex items-start gap-3 border-b border-rose-100 bg-rose-50 p-4 dark:border-rose-900/50 dark:bg-rose-900/20">
                  <div className="mt-0.5 shrink-0 rounded-full bg-rose-200 p-1 text-rose-700 dark:bg-rose-800/50 dark:text-rose-300">
                    <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" /></svg>
                  </div>
                  <h4 className="font-bold leading-tight text-rose-900 dark:text-rose-200">{m.mistake}</h4>
                </header>
                <div className="p-4">
                  <span className="mb-1 block text-xs font-bold uppercase tracking-wider text-rose-500 dark:text-rose-400">{t('lesson.whyIsItWrong', 'Por que está errado?')}</span>
                  <p className="text-sm text-textMain">{m.reason}</p>
                </div>
                <div aria-hidden="true" className="hidden md:block" />
                <div className="p-4 pt-0 md:pt-4">
                  <div className="h-full rounded-lg border border-emerald-100 bg-emerald-50 p-3 dark:border-emerald-900/30 dark:bg-emerald-900/20">
                    <span className="mb-1 flex items-center text-xs font-bold text-emerald-600 dark:text-emerald-400">
                      <svg className="mr-1 h-3.5 w-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" /></svg>
                      {t('lesson.theCorrection', 'A correção')}
                    </span>
                    <p className="text-sm text-emerald-900 dark:text-emerald-200">{m.correction}</p>
                  </div>
                </div>
              </article>
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}
