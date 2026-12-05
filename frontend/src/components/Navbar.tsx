import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { useTheme } from '../contexts/ThemeContext';
import { useTranslation } from 'react-i18next';
import { LogOut, Sun, Moon, Laptop, Globe, Menu, X } from 'lucide-react';

export default function Navbar() {
  const location = useLocation();
  const navigate = useNavigate();
  const { user, logout } = useAuth();
  const { theme, setTheme } = useTheme();
  const { t, i18n } = useTranslation();
  const [menuOpen, setMenuOpen] = useState(false);

  useEffect(() => {
    setMenuOpen(false);
  }, [location.pathname]);

  const links = [
    { name: t('nav.home'), path: '/' },
    { name: t('nav.requestia'), path: '/requestia' },
    { name: t('nav.tracks'), path: '/tracks' },
    { name: t('nav.roadmap'), path: '/jornada' },
    { name: t('nav.status'), path: '/status' },
  ];

  if (user) {
    links.push({ name: t('nav.dashboard'), path: '/dashboard' });
    links.push({ name: t('account.title'), path: '/account' });
  }

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  const toggleLang = () => {
    const newLang = i18n.language === 'pt' ? 'en' : 'pt';
    i18n.changeLanguage(newLang);
  };

  return (
    <nav aria-label={t('nav.main_navigation', 'Navegação principal')} className="glass-panel sticky top-0 z-50 rounded-none border-t-0 border-l-0 border-r-0">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-16">
          <div className="flex items-center">
            <Link to="/" className="flex-shrink-0 font-bold text-xl tracking-tight text-primary-500">
              IntegraLab
            </Link>
            <div className="hidden md:block">
              <div className="ml-10 flex items-baseline space-x-4">
                {links.map((link) => (
                  <Link
                    key={link.path}
                    to={link.path}
                    aria-current={location.pathname === link.path || (link.path !== '/' && location.pathname.startsWith(`${link.path}/`)) ? 'page' : undefined}
                    className={`px-3 py-2 rounded-md text-sm font-medium transition-colors focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500 ${
                      location.pathname === link.path
                        ? 'bg-blue-100 text-blue-700 dark:bg-primary-900/50 dark:text-white'
                        : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 hover:text-slate-950 dark:hover:bg-slate-800 dark:hover:text-white'
                    }`}
                  >
                    {link.name}
                  </Link>
                ))}
              </div>
            </div>
          </div>
          
          <div className="flex items-center gap-2 md:gap-4">
            <button type="button" onClick={toggleLang} className="text-slate-600 dark:text-slate-300 hover:text-slate-950 dark:hover:text-white flex items-center transition-colors focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500" aria-label={t('nav.change_language', 'Alterar idioma')} title={t('nav.change_language', 'Alterar idioma')}>
               <Globe aria-hidden="true" className="h-5 w-5 mr-1" />
               <span className="text-xs uppercase font-bold">{i18n.language}</span>
            </button>
            <div role="group" aria-label={t('nav.appearance', 'Aparência')} className="hidden sm:flex bg-slate-100 dark:bg-slate-800 rounded p-1">
              <button type="button" aria-label={t('nav.light_theme', 'Tema claro')} aria-pressed={theme === 'light'} onClick={() => setTheme('light')} className={`p-1 rounded transition-colors focus-visible:outline focus-visible:outline-2 focus-visible:outline-primary-500 ${theme === 'light' ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-600 dark:text-white' : 'text-slate-500 dark:text-slate-400 hover:text-slate-700 dark:hover:text-slate-300'}`}><Sun aria-hidden="true" className="h-4 w-4" /></button>
              <button type="button" aria-label={t('nav.system_theme', 'Tema do sistema')} aria-pressed={theme === 'system'} onClick={() => setTheme('system')} className={`p-1 rounded transition-colors focus-visible:outline focus-visible:outline-2 focus-visible:outline-primary-500 ${theme === 'system' ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-600 dark:text-white' : 'text-slate-500 dark:text-slate-400 hover:text-slate-700 dark:hover:text-slate-300'}`}><Laptop aria-hidden="true" className="h-4 w-4" /></button>
              <button type="button" aria-label={t('nav.dark_theme', 'Tema escuro')} aria-pressed={theme === 'dark'} onClick={() => setTheme('dark')} className={`p-1 rounded transition-colors focus-visible:outline focus-visible:outline-2 focus-visible:outline-primary-500 ${theme === 'dark' ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-600 dark:text-white' : 'text-slate-500 dark:text-slate-400 hover:text-slate-700 dark:hover:text-slate-300'}`}><Moon aria-hidden="true" className="h-4 w-4" /></button>
            </div>

            <button
              type="button"
              className="md:hidden rounded p-2 text-slate-700 hover:bg-slate-100 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500 dark:text-slate-200 dark:hover:bg-slate-800"
              aria-expanded={menuOpen}
              aria-controls="mobile-primary-navigation"
              aria-label={menuOpen ? t('nav.close_menu', 'Fechar menu') : t('nav.open_menu', 'Abrir menu')}
              onClick={() => setMenuOpen((open) => !open)}
            >
              {menuOpen ? <X aria-hidden="true" className="h-5 w-5" /> : <Menu aria-hidden="true" className="h-5 w-5" />}
            </button>
            
            {!user ? (
              <>
                <Link to="/login" className="hidden md:inline-flex text-slate-700 hover:text-blue-700 hover:bg-blue-50 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-white px-3 py-2 text-sm font-medium rounded-md transition-colors focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500">
                  {t('nav.login')}
                </Link>
                <Link to="/register" className="hidden md:inline-flex bg-blue-600 hover:bg-blue-700 text-white dark:bg-primary-600 dark:hover:bg-primary-500 px-3 py-2 rounded-md text-sm font-medium transition-colors shadow-sm focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500">
                  {t('nav.register')}
                </Link>
              </>
            ) : (
              <div className="hidden md:flex items-center gap-4 ml-4 pl-4 border-l border-slate-200 dark:border-slate-700">
                <span className="text-sm text-slate-700 dark:text-slate-300 font-medium">{user.name}</span>
                <button 
                  onClick={handleLogout}
                  className="text-slate-600 dark:text-slate-400 hover:text-red-500 dark:hover:text-red-400 transition-colors flex items-center gap-1 text-sm font-medium focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500"
                >
                  <LogOut className="h-4 w-4" />
                  {t('nav.logout')}
                </button>
              </div>
            )}
          </div>
        </div>
        <div id="mobile-primary-navigation" hidden={!menuOpen} className="space-y-1 border-t border-borderSubtle py-3 md:hidden">
            {links.map((link) => (
              <Link
                key={link.path}
                to={link.path}
                aria-current={location.pathname === link.path || (link.path !== '/' && location.pathname.startsWith(`${link.path}/`)) ? 'page' : undefined}
                className={`block rounded-md px-3 py-2 text-sm font-medium focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500 ${location.pathname === link.path ? 'bg-blue-100 text-blue-700 dark:bg-primary-900/50 dark:text-white' : 'text-slate-700 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800'}`}
              >
                {link.name}
              </Link>
            ))}
            <div role="group" aria-label={t('nav.appearance', 'Aparência')} className="flex flex-wrap gap-2 px-3 py-2 sm:hidden">
              <button type="button" aria-label={t('nav.light_theme', 'Tema claro')} aria-pressed={theme === 'light'} onClick={() => setTheme('light')} className="rounded-md border border-borderSubtle px-3 py-2 text-sm text-textPrimary focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500">
                {t('nav.light_theme', 'Tema claro')}
              </button>
              <button type="button" aria-label={t('nav.system_theme', 'Tema do sistema')} aria-pressed={theme === 'system'} onClick={() => setTheme('system')} className="rounded-md border border-borderSubtle px-3 py-2 text-sm text-textPrimary focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500">
                {t('nav.system_theme', 'Tema do sistema')}
              </button>
              <button type="button" aria-label={t('nav.dark_theme', 'Tema escuro')} aria-pressed={theme === 'dark'} onClick={() => setTheme('dark')} className="rounded-md border border-borderSubtle px-3 py-2 text-sm text-textPrimary focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500">
                {t('nav.dark_theme', 'Tema escuro')}
              </button>
            </div>
            {!user ? (
              <>
                <Link to="/login" className="block rounded-md px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500">{t('nav.login')}</Link>
                <Link to="/register" className="block rounded-md px-3 py-2 text-sm font-medium text-primary-700 hover:bg-primary-50 dark:text-primary-300 dark:hover:bg-slate-800 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500">{t('nav.register')}</Link>
              </>
            ) : (
              <button type="button" onClick={handleLogout} className="flex w-full items-center gap-2 rounded-md px-3 py-2 text-left text-sm font-medium text-red-600 hover:bg-red-50 dark:text-red-400 dark:hover:bg-slate-800 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary-500">
                <LogOut aria-hidden="true" className="h-4 w-4" />{t('nav.logout')}
              </button>
            )}
          </div>
      </div>
    </nav>
  );
}
