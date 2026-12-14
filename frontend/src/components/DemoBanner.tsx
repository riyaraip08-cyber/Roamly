import { useSystemStatus } from '../hooks/useSystemStatus'

/** Shown on every page while any provider serves fictional data. */
export function DemoBanner() {
  const { data } = useSystemStatus()
  if (!data || !Object.values(data.providers).includes('DEMO')) {
    return null
  }

  return (
    <p className="border-b border-warning-line bg-warning-soft px-4 py-2 text-center text-sm text-ink">
      Demo mode: some data is fictional and is not real prices or availability.
    </p>
  )
}
