import type { MouseEvent } from 'react'
import { Link, Outlet } from 'react-router'
import { useAccount } from '../hooks/useAccount'
import { useSignOut } from '../hooks/useSignOut'
import { DemoBanner } from './DemoBanner'
import { BottomNav, SideNav } from './navigation'
import { ThemeToggle } from './ThemeToggle'

const barButton =
  'btn border border-white/30 text-sidebar-ink hover:bg-white/10 focus-visible:ring-white focus-visible:ring-offset-sidebar'

/** Moves focus without adding "#main" to the address. */
function skipToContent(event: MouseEvent) {
  event.preventDefault()
  document.getElementById('main')?.focus()
}

/** One shell for every page: a sidebar on wide screens, a top and a bottom bar on narrow ones. */
export function Layout() {
  const { data: account } = useAccount()
  const signOut = useSignOut()

  return (
    <div className="min-h-screen bg-canvas text-ink md:grid md:grid-cols-[14rem_minmax(0,1fr)]">
      <a
        href="#main"
        onClick={skipToContent}
        className="sr-only z-30 rounded-lg bg-surface px-4 py-2 font-semibold text-ink shadow-raised focus:not-sr-only focus:fixed focus:top-3 focus:left-3"
      >
        Skip to content
      </a>
      <header className="flex items-center justify-between gap-2 bg-sidebar px-4 py-3 text-sidebar-ink md:sticky md:top-0 md:h-screen md:flex-col md:items-stretch md:justify-start md:gap-6 md:overflow-y-auto md:py-5">
        <Link to="/" className="font-display text-2xl tracking-wide text-white md:px-3">
          ATLAS
        </Link>
        <SideNav />
        <div className="flex items-center gap-2 md:mt-auto md:flex-col md:items-stretch">
          <Link to="/map" className={`${barButton} md:hidden`}>
            Map
          </Link>
          {account ? (
            <>
              <p className="hidden items-center gap-2 text-sm md:flex">
                <span
                  aria-hidden="true"
                  className="flex size-9 shrink-0 items-center justify-center rounded-full bg-highlight font-semibold text-[#14241d]"
                >
                  {account.displayName.slice(0, 1).toUpperCase()}
                </span>
                <span className="min-w-0 truncate">{account.displayName}</span>
              </p>
              <button
                type="button"
                className={`${barButton} hidden md:inline-flex`}
                onClick={() => signOut.mutate()}
                disabled={signOut.isPending}
              >
                Sign out
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className={barButton}>
                Sign in
              </Link>
              <Link
                to="/register"
                className="btn hidden bg-white text-[#183D32] hover:bg-[#D9E3D8] md:inline-flex"
              >
                Create account
              </Link>
            </>
          )}
          <ThemeToggle className={`${barButton} md:self-start`} />
        </div>
      </header>
      <div className="flex min-w-0 flex-col pb-[calc(3.5rem+env(safe-area-inset-bottom))] md:pb-0">
        <DemoBanner />
        <main
          id="main"
          tabIndex={-1}
          className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 focus:outline-none md:px-6 md:py-8"
        >
          <Outlet />
        </main>
        <footer className="border-t border-line bg-surface px-4 py-5 text-center text-sm text-subtle">
          <p className="font-display text-base text-ink">Find your somewhere.</p>
          <p>A non-commercial portfolio project. It does not make bookings or take payments.</p>
          <p className="space-x-4">
            <Link to="/credits" className="underline hover:text-ink">
              Credits
            </Link>
            <Link to="/status" className="underline hover:text-ink">
              Service status
            </Link>
          </p>
        </footer>
      </div>
      <BottomNav />
    </div>
  )
}
