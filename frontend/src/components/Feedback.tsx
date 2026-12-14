import type { ReactNode } from 'react'
import { ApiError } from '../services/apiClient'

/** A placeholder in the shape of content, announced to screen readers as loading. */
export function Loading() {
  return (
    <div role="status" className="space-y-3 py-6">
      <span className="sr-only">Loading…</span>
      {['h-6 w-1/3', 'h-28 w-full', 'h-4 w-2/3'].map((shape) => (
        <div
          key={shape}
          aria-hidden="true"
          className={`animate-pulse rounded-xl bg-muted ${shape}`}
        />
      ))}
    </div>
  )
}

export function EmptyState({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="card mt-6 py-10 text-center">
      <p className="font-display text-xl">{title}</p>
      {children && <div className="mt-2 text-subtle">{children}</div>}
    </div>
  )
}

export function ErrorNotice({ error }: { error: unknown }) {
  const known = error instanceof ApiError
  return (
    <p role="alert" className="rounded-lg border border-danger/40 bg-danger-soft p-3 text-danger">
      {known ? error.message : 'Something went wrong. Check your connection and try again.'}
      {known && error.status >= 500 && error.requestId ? ` (reference ${error.requestId})` : ''}
    </p>
  )
}
