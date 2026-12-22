import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { api, ApiError } from '../../lib/api';
import { errorMessage } from '../../lib/errorMessage';
import { useAuth } from '../../contexts/AuthContext';

export default function AccountAction({ mode }: { mode: 'forgot' | 'reset' | 'verify' | 'change' }) {
  const { t } = useTranslation();
  const { user, logout } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [currentPassword, setCurrentPassword] = useState('');
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [token] = useState(() => new URLSearchParams(window.location.hash.slice(1)).get('token') || '');
  const [done, setDone] = useState(false);
  const errorText = (error: unknown) => error instanceof ApiError && error.status === 503
    ? t('account.emailUnavailable') : errorMessage(error, t);

  async function submit(event: FormEvent) {
    event.preventDefault(); setError(''); setMessage('');
    if ((mode === 'reset' || mode === 'verify') && !token) { setError(t('account.missingToken')); return; }
    setPending(true);
    try {
      await api.accountAction(mode, { email, password, currentPassword, token });
      if (mode === 'change') await logout();
      if (mode === 'reset' || mode === 'verify') window.history.replaceState(null, '', window.location.pathname);
      setPassword(''); setCurrentPassword(''); setDone(true);
      setMessage(t(mode === 'forgot' ? 'account.requested' : 'account.completed'));
    } catch (error) { setError(errorText(error)); }
    finally { setPending(false); }
  }
  async function requestVerification() {
    setPending(true); setError(''); setMessage('');
    try { await api.accountAction('requestVerification'); setMessage(t('account.requested')); }
    catch (error) { setError(errorText(error)); }
    finally { setPending(false); }
  }
  const field = 'mt-2 w-full rounded-lg border border-borderSubtle bg-white p-3 text-slate-950 dark:bg-slate-800 dark:text-white';
  return <div className="mx-auto my-12 w-full max-w-lg px-4">
    <section className="glass-panel rounded-2xl p-8">
      <h1 className="text-3xl font-bold">{t(`account.${mode === 'change' ? 'title' : mode}`)}</h1>
      {error && <p role="alert" className="mt-4 text-red-700 dark:text-red-300">{error}</p>}
      {message && <p role="status" className="mt-4">{message}</p>}
      {mode === 'change' && <div className="my-6 space-y-3">
        <p>{user?.email}</p>
        <p>{t(user?.emailVerified ? 'account.verified' : 'account.unverified')}</p>
        {!user?.emailVerified && <button type="button" disabled={pending} onClick={() => void requestVerification()} className="rounded-lg border px-4 py-2">{t('account.requestVerification')}</button>}
      </div>}
      {!done && <form onSubmit={event => void submit(event)} className="mt-6 space-y-5">
        {mode === 'forgot' && <label className="block" htmlFor="account-email">{t('auth.email')}<input id="account-email" type="email" required autoComplete="email" value={email} onChange={e => setEmail(e.target.value)} className={field} /></label>}
        {mode === 'change' && <label className="block" htmlFor="account-current">{t('account.currentPassword')}<input id="account-current" type="password" required autoComplete="current-password" value={currentPassword} onChange={e => setCurrentPassword(e.target.value)} className={field} /></label>}
        {(mode === 'change' || mode === 'reset') && <label className="block" htmlFor="account-new">{t('account.newPassword')}<input id="account-new" type="password" required minLength={12} maxLength={72} autoComplete="new-password" value={password} onChange={e => setPassword(e.target.value)} className={field} /><span className="mt-2 block text-sm">{t('account.passwordHint')}</span></label>}
        <button disabled={pending} type="submit" className="min-h-11 rounded-lg bg-primary-600 px-5 py-3 font-bold text-white disabled:opacity-50">{t(pending ? 'account.sending' : mode === 'verify' ? 'account.verify' : 'account.submit')}</button>
      </form>}
      {!user && <Link to="/login" className="mt-6 block text-primary-600 underline">{t('nav.login')}</Link>}
    </section>
  </div>;
}
