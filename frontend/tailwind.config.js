/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'selector',
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: {
          50: '#eff6ff',
          100: '#dbeafe',
          200: '#bfdbfe',
          300: '#93c5fd',
          400: '#60a5fa',
          500: '#3b82f6',
          600: '#2563eb',
          700: '#1d4ed8',
          800: '#1e40af',
          900: '#1e3a8a',
          950: '#172554',
        },
        background: 'var(--bg-app)',
        surface: 'var(--bg-surface)',
        surfaceElevated: 'var(--bg-surface-elevated)',
        textPrimary: 'var(--text-primary)',
        textMain: 'var(--text-primary)',
        textSecondary: 'var(--text-secondary)',
        textMuted: 'var(--text-muted)',
        borderSubtle: 'var(--border-subtle)',
        borderStrong: 'var(--border-strong)',
        glowPrimary: 'var(--glow-primary)',
      }
    },
  },
  plugins: [],
}
