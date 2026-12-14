import { useSystemStatus } from '../hooks/useSystemStatus'
import { ApiError } from '../services/apiClient'
import type { ProviderMode } from '../types/system'

const modeLabel: Record<ProviderMode, string> = {
  LIVE: 'Live',
  DEMO: 'Demo data',
  OFF: 'Not available',
}

export function SystemStatusPanel() {
  const { data, error, isPending, refetch } = useSystemStatus()

  return (
    <section aria-labelledby="status-heading" className="mt-12">
      <h2 id="status-heading" className="text-lg font-medium">
        Data sources
      </h2>
      {isPending && <p className="mt-2 text-subtle">Checking the server…</p>}
      {error && (
        <div
          role="alert"
          className="mt-2 rounded border border-danger/40 bg-danger-soft p-3 text-danger"
        >
          <p>Cannot reach the ATLAS server.</p>
          {error instanceof ApiError && error.requestId && (
            <p className="text-sm">Reference: {error.requestId}</p>
          )}
          <button type="button" className="mt-2 underline" onClick={() => void refetch()}>
            Try again
          </button>
        </div>
      )}
      {data && (
        <ul className="mt-2 divide-y divide-line">
          {Object.entries(data.providers)
            .sort(([a], [b]) => a.localeCompare(b))
            .map(([name, mode]) => (
              <li key={name} className="flex justify-between py-2">
                <span className="capitalize">{name}</span>
                <span>{modeLabel[mode]}</span>
              </li>
            ))}
        </ul>
      )}
    </section>
  )
}
