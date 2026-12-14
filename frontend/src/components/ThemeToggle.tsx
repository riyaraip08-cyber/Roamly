import { setTheme, useTheme } from '../utils/theme'

export function ThemeToggle({ className = 'btn' }: { className?: string }) {
  const dark = useTheme() === 'dark'
  return (
    <button
      type="button"
      aria-pressed={dark}
      aria-label="Dark theme"
      title={dark ? 'Switch to light theme' : 'Switch to dark theme'}
      onClick={() => setTheme(dark ? 'light' : 'dark')}
      className={`${className} px-2.5`}
    >
      <svg
        viewBox="0 0 24 24"
        className="size-5"
        fill="none"
        stroke="currentColor"
        aria-hidden="true"
      >
        {dark ? (
          <path
            strokeWidth="1.8"
            strokeLinecap="round"
            d="M12 3v2m0 14v2M3 12h2m14 0h2M5.6 5.6 7 7m10 10 1.4 1.4m0-12.8L17 7M7 17l-1.4 1.4M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8Z"
          />
        ) : (
          <path
            strokeWidth="1.8"
            strokeLinejoin="round"
            d="M20 14.5A8 8 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5Z"
          />
        )}
      </svg>
    </button>
  )
}
