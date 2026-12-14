import { useMutation } from '@tanstack/react-query'
import type { FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { ErrorNotice } from '../components/Feedback'
import { useSetAccount } from '../hooks/useAccount'
import { send } from '../services/apiClient'
import { profileSchema } from '../types/domain'

export function AuthPage({ mode }: { mode: 'login' | 'register' }) {
  const registering = mode === 'register'
  const setAccount = useSetAccount()
  const navigate = useNavigate()
  const location = useLocation()
  const from = (location.state as { from?: string } | null)?.from ?? '/trips'

  const submit = useMutation({
    mutationFn: async (form: Record<string, FormDataEntryValue>) =>
      profileSchema.parse(await send('POST', `/api/v1/auth/${mode}`, form)),
    onSuccess: async (profile) => {
      setAccount(profile)
      await navigate(from, { replace: true })
    },
  })

  function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    submit.mutate(Object.fromEntries(new FormData(event.currentTarget)))
  }

  return (
    <div className="mx-auto max-w-md">
      <h1 className="text-2xl font-bold">{registering ? 'Create your account' : 'Sign in'}</h1>
      <form onSubmit={onSubmit} className="card mt-4 space-y-4" key={mode}>
        {registering && (
          <label className="block text-sm font-medium">
            Your name
            <input
              name="displayName"
              className="field"
              required
              maxLength={60}
              autoComplete="name"
            />
          </label>
        )}
        <label className="block text-sm font-medium">
          Email
          <input name="email" type="email" className="field" required autoComplete="email" />
        </label>
        <label className="block text-sm font-medium">
          Password
          <input
            name="password"
            type="password"
            className="field"
            required
            minLength={registering ? 10 : undefined}
            maxLength={72}
            autoComplete={registering ? 'new-password' : 'current-password'}
          />
        </label>
        {registering && <p className="text-xs text-slate-500">At least 10 characters.</p>}
        {submit.isError && <ErrorNotice error={submit.error} />}
        <button type="submit" className="btn-primary w-full" disabled={submit.isPending}>
          {registering ? 'Create account' : 'Sign in'}
        </button>
      </form>
      <p className="mt-4 text-center text-sm text-slate-600">
        {registering ? 'Already have an account?' : 'New to Roamly?'}{' '}
        <Link
          to={registering ? '/login' : '/register'}
          state={location.state}
          className="font-medium text-teal-800 underline"
        >
          {registering ? 'Sign in' : 'Create one'}
        </Link>
      </p>
    </div>
  )
}
