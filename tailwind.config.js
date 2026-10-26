/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        sand: {
          bg: 'var(--bg-page)',
          surface: 'var(--bg-surface)',
          'surface-secondary': 'var(--bg-surface-secondary)',
          sidebar: 'var(--bg-sidebar)',
          text: 'var(--text-primary)',
          'text-secondary': 'var(--text-secondary)',
          accent: 'var(--accent-primary)',
          'accent-hover': 'var(--accent-hover)',
          'accent-soft': 'var(--accent-soft)',
          border: 'var(--border-color)',
          'border-strong': 'var(--border-strong)',
          muted: 'var(--muted-neutral)',
        },
        status: {
          success: {
            text: 'var(--status-success-text)',
            bg: 'var(--status-success-bg)',
          },
          pending: {
            text: 'var(--status-pending-text)',
            bg: 'var(--status-pending-bg)',
          },
          processing: {
            text: 'var(--status-processing-text)',
            bg: 'var(--status-processing-bg)',
          },
          failed: {
            text: 'var(--status-failed-text)',
            bg: 'var(--status-failed-bg)',
          },
          neutral: {
            text: 'var(--status-neutral-text)',
            bg: 'var(--status-neutral-bg)',
          },
        }
      },
      fontFamily: {
        sans: ['Inter', '-apple-system', 'BlinkMacSystemFont', '"Segoe UI"', 'Roboto', 'sans-serif'],
      },
      boxShadow: {
        'subtle': '0 1px 3px rgba(53, 46, 41, 0.05), 0 1px 2px rgba(53, 46, 41, 0.03)',
        'modal': '0 10px 25px -5px rgba(53, 46, 41, 0.15), 0 8px 10px -6px rgba(53, 46, 41, 0.1)',
      }
    },
  },
  plugins: [],
}
