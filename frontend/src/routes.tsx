import type { RouteObject } from 'react-router'
import { AppShell } from './components/AppShell'
import { Layout } from './components/Layout'
import { RequireAccount } from './components/RequireAccount'
import { AccountPage } from './pages/AccountPage'
import { AuthPage } from './pages/AuthPage'
import { BudgetPage } from './pages/BudgetPage'
import { CreditsPage } from './pages/CreditsPage'
import { DestinationsPage } from './pages/DestinationsPage'
import { LandingPage } from './pages/LandingPage'
import { MapPage } from './pages/MapPage'
import { NewTripPage } from './pages/NewTripPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { PlanPage } from './pages/PlanPage'
import { StatusPage } from './pages/StatusPage'
import { TripPage } from './pages/TripPage'
import { TripsPage } from './pages/TripsPage'

export const routes: RouteObject[] = [
  {
    element: <Layout />,
    children: [
      { path: '/', element: <LandingPage /> },
      { path: '/destinations', element: <DestinationsPage /> },
      { path: '/destinations/:slug', element: <DestinationsPage /> },
      { path: '/credits', element: <CreditsPage /> },
      { path: '/map', element: <MapPage /> },
      { path: '/login', element: <AuthPage mode="login" /> },
      { path: '/register', element: <AuthPage mode="register" /> },
      { path: '/status', element: <StatusPage /> },
      {
        element: <RequireAccount />,
        children: [
          {
            element: <AppShell />,
            children: [
              { path: '/trips', element: <TripsPage /> },
              { path: '/trips/new', element: <NewTripPage /> },
              { path: '/trips/:id', element: <TripPage /> },
              { path: '/plan', element: <PlanPage /> },
              { path: '/plan/:id', element: <PlanPage /> },
              { path: '/budget', element: <BudgetPage /> },
              { path: '/budget/:id', element: <BudgetPage /> },
              { path: '/account', element: <AccountPage /> },
            ],
          },
        ],
      },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
