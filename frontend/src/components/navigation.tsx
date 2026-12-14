import { NavLink } from 'react-router'

/**
 * The app's destinations. `bottom` is the shorter name used in the phone bar; items without it are
 * reached on phones from the top bar (Map) or the profile page (Budget). A screen is listed only
 * once it works.
 */
const items = [
  {
    to: '/',
    label: 'Explore',
    bottom: 'Home',
    icon: 'M3 11.5 12 4l9 7.5M5 10v10h5v-6h4v6h5V10',
  },
  {
    to: '/destinations',
    label: 'Destinations',
    bottom: 'Discover',
    icon: 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18Zm3.5 5.5-2 5-5 2 2-5Z',
  },
  { to: '/map', label: 'Map', icon: 'm3 6 6-2 6 2 6-2v14l-6 2-6-2-6 2ZM9 4v14m6-12v14' },
  {
    to: '/plan',
    label: 'Itinerary',
    bottom: 'Plan',
    icon: 'M7 3v4m10-4v4M4 9h16M5 5h14a1 1 0 0 1 1 1v14H4V6a1 1 0 0 1 1-1Zm3 9h3m-3 3h7',
  },
  {
    to: '/trips',
    label: 'My Trips',
    bottom: 'Trips',
    icon: 'M9 7V4h6v3M4 7h16v13H4Zm4 0v13m8-13v13',
  },
  { to: '/budget', label: 'Budget Planner', icon: 'M7 5h10M7 9h10M9 5c6 0 6 8 0 8H7l8 7' },
  {
    to: '/account',
    label: 'Account',
    bottom: 'Profile',
    icon: 'M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8ZM4 21c1-4 4-6 8-6s7 2 8 6',
  },
]

function Icon({ path }: { path: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      className="size-5 shrink-0"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d={path} />
    </svg>
  )
}

/** Sidebar links on wide screens. */
export function SideNav() {
  return (
    <nav aria-label="Main" className="hidden flex-col gap-1 md:flex">
      {items.map((item) => (
        <NavLink
          key={item.to}
          to={item.to}
          end={item.to === '/'}
          className={({ isActive }) =>
            `flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium focus-visible:ring-2 focus-visible:ring-white focus-visible:outline-none ${isActive ? 'bg-white/15 text-white' : 'hover:bg-white/10'}`
          }
        >
          <Icon path={item.icon} />
          {item.label}
        </NavLink>
      ))}
    </nav>
  )
}

/** Fixed bar at the bottom of narrow screens. */
export function BottomNav() {
  return (
    <nav
      aria-label="Bottom"
      className="fixed inset-x-0 bottom-0 z-20 grid grid-cols-5 border-t border-line bg-surface pb-[env(safe-area-inset-bottom)] md:hidden"
    >
      {items.map(
        (item) =>
          item.bottom && (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/'}
              className={({ isActive }) =>
                `flex min-h-14 flex-col items-center justify-center gap-0.5 text-xs font-medium focus-visible:ring-2 focus-visible:ring-primary focus-visible:outline-none focus-visible:ring-inset ${isActive ? 'bg-sage text-ink' : 'text-subtle'}`
              }
            >
              <Icon path={item.icon} />
              {item.bottom}
            </NavLink>
          ),
      )}
    </nav>
  )
}
