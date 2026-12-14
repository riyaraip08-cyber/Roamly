import { Navigate, Outlet, useLocation } from 'react-router'
import { useAccount } from '../hooks/useAccount'
import { ErrorNotice, Loading } from './Feedback'

/** Sends guests to sign in. The server enforces access; this only avoids showing a broken page. */
export function RequireAccount() {
  const account = useAccount()
  const location = useLocation()
  if (account.isPending) return <Loading />
  if (account.isError) return <ErrorNotice error={account.error} />
  if (!account.data) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
  }
  return <Outlet />
}
