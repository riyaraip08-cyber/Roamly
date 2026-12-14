import { ApiError } from '../services/apiClient'

export function Loading() {
  return (
    <p role="status" className="py-8 text-center text-slate-500">
      Loading…
    </p>
  )
}

export function ErrorNotice({ error }: { error: unknown }) {
  const known = error instanceof ApiError
  return (
    <p role="alert" className="rounded-lg border border-red-200 bg-red-50 p-3 text-red-800">
      {known ? error.message : 'Something went wrong. Check your connection and try again.'}
      {known && error.status >= 500 && error.requestId ? ` (reference ${error.requestId})` : ''}
    </p>
  )
}
