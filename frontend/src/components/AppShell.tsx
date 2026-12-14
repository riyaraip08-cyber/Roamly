import { NavLink, Outlet } from 'react-router'
import { useAccount } from '../hooks/useAccount'

const links = [
  { to: '/trips', label: 'Trips' },
  { to: '/plan', label: 'Itinerary' },
  { to: '/budget', label: 'Budget' },
  { to: '/map', label: 'Map' },
  { to: '/destinations', label: 'Explore' },
  { to: '/account', label: 'Account' },
]

/** The signed-in area: a sidebar on wide screens, a tab row on narrow ones. */
export function AppShell() {
  const { data: account } = useAccount()
  return (
    <div className="overflow-hidden rounded-[1.25rem] border border-line bg-surface shadow-sm md:grid md:min-h-[36rem] md:grid-cols-[13rem_minmax(0,1fr)]">
      <div className="flex flex-col justify-between gap-4 bg-sidebar p-4 text-sidebar-ink">
        <nav aria-label="Dashboard" className="flex flex-wrap gap-1 md:flex-col">
          {links.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              className={({ isActive }) =>
                `rounded-lg px-3 py-2 text-sm font-medium ${isActive ? 'bg-white/15 text-white' : 'hover:bg-white/10'}`
              }
            >
              {link.label}
            </NavLink>
          ))}
        </nav>
        {account && (
          <p className="hidden items-center gap-2 text-sm md:flex">
            <span className="flex size-9 items-center justify-center rounded-full bg-highlight font-semibold text-[#14241d]">
              {account.displayName.slice(0, 1).toUpperCase()}
            </span>
            {account.displayName}
          </p>
        )}
      </div>
      <div className="min-w-0 bg-canvas p-4 sm:p-6">
        <Outlet />
      </div>
    </div>
  )
}
