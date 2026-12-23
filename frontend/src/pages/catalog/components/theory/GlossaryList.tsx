import { useTranslation } from 'react-i18next';

export interface GlossaryItemRich {
  term: string;
  acronym?: string;
  definition: string;
  importance?: string;
  example?: string;
  lessonContext?: string;
}

interface GlossaryListProps {
  glossaryJson: string;
}

export default function GlossaryList({ glossaryJson }: GlossaryListProps) {
  const { t } = useTranslation();
  
  let items: GlossaryItemRich[] = [];
  try {
    items = JSON.parse(glossaryJson);
  } catch (e) {
    console.error("Failed to parse glossary", e);
    return null;
  }

  if (!Array.isArray(items) || items.length === 0) return null;

  const rows = Array.from({ length: Math.ceil(items.length / 2) }, (_, index) =>
    items.slice(index * 2, index * 2 + 2)
  );

  return (
    <div className="mb-12 bg-slate-50 dark:bg-slate-800/40 rounded-2xl p-6 border border-borderSubtle">
      <h3 className="text-xl font-bold text-textMain mb-6 flex items-center">
        <svg className="w-5 h-5 mr-2 text-slate-500" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253" /></svg>
        {t('lesson.glossary', 'Glossário Rápido')}
      </h3>
      <div className="grid grid-cols-1 gap-6 xl:auto-rows-fr">
        {rows.map((row, rowIndex) => (
          <div key={rowIndex} className="grid grid-cols-1 gap-6 xl:grid-cols-2 xl:gap-y-0 xl:grid-rows-[auto_auto_1fr_auto]">
            {row.map((item, itemIndex) => (
              <div key={`${item.term}-${itemIndex}`} className="rounded-xl border border-borderSubtle bg-white p-5 shadow-sm transition-colors hover:border-indigo-300 dark:bg-slate-900/50 dark:hover:border-indigo-700 xl:row-span-4 xl:grid xl:[grid-template-rows:subgrid]">
                <dt className="mb-1 flex flex-col items-start gap-1 text-lg font-extrabold text-indigo-700 dark:text-indigo-400">
                  {item.term}
                  {item.acronym && <span className="block break-words text-xs font-mono font-normal text-slate-500">({item.acronym})</span>}
                </dt>
                <dd className="text-sm leading-relaxed text-textMain">{item.definition}</dd>
                <div aria-hidden="true" className="hidden xl:block" />

                {(item.importance || item.example || item.lessonContext) && (
                  <dd className="space-y-2 border-t border-borderSubtle pt-3">
                    {item.importance && (
                      <div className="text-xs">
                        <span className="mr-1 font-bold text-slate-500 dark:text-slate-400">{t('glossary.importance')}</span>
                        <span className="text-textMuted">{item.importance}</span>
                      </div>
                    )}
                    {item.example && (
                      <div className="break-words whitespace-pre-wrap rounded border border-borderSubtle bg-slate-50 p-3 font-mono text-xs leading-relaxed text-textMain dark:bg-slate-800">
                        {item.example}
                      </div>
                    )}
                    {item.lessonContext && (
                      <div className="rounded border border-indigo-100 bg-indigo-50 p-2 text-xs dark:border-indigo-900/50 dark:bg-indigo-900/10">
                        <span className="mb-1 mr-1 flex items-center font-bold text-indigo-700 dark:text-indigo-400">
                          <svg className="mr-1 h-3.5 w-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 16h-1v-4h-1m1-4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>
                          {t('lesson.lessonContext', 'Relação com esta aula')}
                        </span>
                        <span className="text-indigo-900 dark:text-indigo-200">{item.lessonContext}</span>
                      </div>
                    )}
                  </dd>
                )}
              </div>
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}
