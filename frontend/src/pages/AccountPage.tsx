import { useMutation } from '@tanstack/react-query'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { ErrorNotice } from '../components/Feedback'
import { useAccount, useSetAccount } from '../hooks/useAccount'
import { useSignOut } from '../hooks/useSignOut'
import { send } from '../services/apiClient'

export function AccountPage() {
  const { data: account } = useAccount()
  const setAccount = useSetAccount()
  const navigate = useNavigate()
  const signOut = useSignOut()
  const remove = useMutation({
    mutationFn: (password: string) => send('DELETE', '/api/v1/me', { password }),
    onSuccess: async () => {
      await navigate('/', { replace: true })
      setAccount(null)
    },
  })

  function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    remove.mutate(String(new FormData(event.currentTarget).get('password')))
  }

  return (
    <div className="mx-auto max-w-md space-y-6">
      <h1 className="font-display text-3xl">Account</h1>
      <div className="card">
        <p className="font-semibold">{account?.displayName}</p>
        <p className="text-subtle">{account?.email}</p>
      </div>
      {/* The phone bar has no room for these; wide screens show them in the sidebar. */}
      <div className="flex flex-wrap gap-2 md:hidden">
        <Link to="/budget" className="btn-secondary">
          Budget planner
        </Link>
        <button
          type="button"
          className="btn-secondary"
          onClick={() => signOut.mutate()}
          disabled={signOut.isPending}
        >
          Sign out
        </button>
      </div>
      {signOut.isError && <ErrorNotice error={signOut.error} />}
      <form onSubmit={onSubmit} className="card space-y-3 border-danger/40">
        <h2 className="font-semibold text-danger">Delete account</h2>
        <p className="text-sm text-subtle">
          This permanently removes your account and all your trips.
        </p>
        <label className="block text-sm font-medium">
          Confirm your password
          <input
            name="password"
            type="password"
            className="field"
            required
            autoComplete="current-password"
          />
        </label>
        {remove.isError && <ErrorNotice error={remove.error} />}
        <button type="submit" className="btn-danger" disabled={remove.isPending}>
          Delete my account
        </button>
      </form>
    </div>
  )
}
