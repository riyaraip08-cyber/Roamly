import { useMutation } from '@tanstack/react-query'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router'
import { ErrorNotice } from '../components/Feedback'
import { useAccount, useSetAccount } from '../hooks/useAccount'
import { send } from '../services/apiClient'

export function AccountPage() {
  const { data: account } = useAccount()
  const setAccount = useSetAccount()
  const navigate = useNavigate()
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
      <h1 className="text-3xl font-bold">Account</h1>
      <div className="card">
        <p className="font-semibold">{account?.displayName}</p>
        <p className="break-all text-slate-600">{account?.email}</p>
      </div>
      <form onSubmit={onSubmit} className="card space-y-3 border-red-200">
        <h2 className="font-semibold text-red-800">Delete account</h2>
        <p className="text-sm text-slate-600">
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
