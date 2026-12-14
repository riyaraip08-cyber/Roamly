import { Link, Outlet } from 'react-router'
import { DemoBanner } from './DemoBanner'

export function Layout() {
  return (
    <div className="flex min-h-screen flex-col bg-white text-slate-900">
      <DemoBanner />
      <header className="border-b border-slate-200">
        <div className="mx-auto max-w-4xl px-4 py-4">
          <Link to="/" className="text-lg font-semibold text-teal-800">
            Roamly
          </Link>
        </div>
      </header>
      <main className="mx-auto w-full max-w-4xl flex-1 px-4 py-10">
        <Outlet />
      </main>
      <footer className="border-t border-slate-200 px-4 py-4 text-center text-sm text-slate-500">
        A non-commercial portfolio project. It does not make bookings or take payments.
      </footer>
    </div>
  )
}
