import { useMutation } from '@tanstack/react-query'
import { Link, NavLink, Outlet, useNavigate } from 'react-router'
import { useAccount, useSetAccount } from '../hooks/useAccount'
import { send } from '../services/apiClient'
import { DemoBanner } from './DemoBanner'

const navClass = ({ isActive }: { isActive: boolean }) =>
  `rounded-md px-3 py-1.5 text-sm font-medium ${isActive ? 'bg-teal-50 text-teal-800' : 'text-slate-600 hover:text-slate-900'}`

export function Layout() {
  const { data: account } = useAccount()
  const setAccount = useSetAccount()
  const navigate = useNavigate()
  const signOut = useMutation({
    mutationFn: () => send('POST', '/api/v1/auth/logout'),
    onSuccess: async () => {
      await navigate('/')
      setAccount(null)
    },
  })

  return (
    <div className="flex min-h-screen flex-col bg-slate-50 text-slate-900">
      <DemoBanner />
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-2 px-4 py-3">
          <Link to="/" className="text-xl font-bold tracking-tight text-teal-800">
            Roamly
          </Link>
          <nav aria-label="Main" className="flex flex-wrap items-center gap-1">
            <NavLink to="/destinations" className={navClass}>
              Destinations
            </NavLink>
            <NavLink to="/map" className={navClass}>
              Map
            </NavLink>
            {account ? (
              <>
                <NavLink to="/trips" className={navClass}>
                  Dashboard
                </NavLink>
                <button
                  type="button"
                  className="btn-secondary ml-1"
                  onClick={() => signOut.mutate()}
                  disabled={signOut.isPending}
                >
                  Sign out
                </button>
              </>
            ) : (
              <>
                <NavLink to="/login" className={navClass}>
                  Sign in
                </NavLink>
                <Link to="/register" className="btn-primary ml-1">
                  Create account
                </Link>
              </>
            )}
          </nav>
        </div>
      </header>
      <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-8">
        <Outlet />
      </main>
      <footer className="border-t border-slate-200 bg-white px-4 py-5 text-center text-sm text-slate-500">
        <p>A non-commercial portfolio project. It does not make bookings or take payments.</p>
        <p className="space-x-4">
          <Link to="/credits" className="underline hover:text-slate-700">
            Credits
          </Link>
          <Link to="/status" className="underline hover:text-slate-700">
            Service status
          </Link>
        </p>
      </footer>
    </div>
  )
}
