import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { DestinationCard } from '../components/DestinationCard'
import { DestinationPanel } from '../components/DestinationPanel'
import { ErrorNotice, Loading } from '../components/Feedback'
import { useDestinations } from '../hooks/useDestinations'

export function DestinationsPage() {
  const { slug } = useParams()
  const destinations = useDestinations()
  const [search, setSearch] = useState('')
  const [tag, setTag] = useState<string | null>(null)

  const all = destinations.data ?? []
  const tags = [...new Set(all.flatMap((destination) => destination.tags))].sort()
  const term = search.trim().toLowerCase()
  const shown = all.filter(
    (destination) =>
      (!tag || destination.tags.includes(tag)) &&
      `${destination.name} ${destination.state}`.toLowerCase().includes(term),
  )

  // Wide screens keep the list beside a panel; narrow ones show one or the other.
  const panelSlug = slug ?? shown[0]?.slug

  return (
    <div className="lg:grid lg:grid-cols-[minmax(0,1fr)_24rem] lg:gap-6">
      <div className={slug ? 'hidden lg:block' : ''}>
        <h1 className="text-3xl font-bold">Destinations</h1>
        <label className="mt-4 block max-w-sm text-sm font-medium">
          Search by place or state
          <input
            type="search"
            className="field"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />
        </label>
        <div className="mt-3 flex flex-wrap gap-2" role="group" aria-label="Filter by interest">
          {[null, ...tags].map((name) => (
            <button
              key={name ?? 'all'}
              type="button"
              aria-pressed={tag === name}
              onClick={() => setTag(name)}
              className={`cursor-pointer rounded-full border px-3 py-1 text-sm ${tag === name ? 'border-slate-900 bg-slate-900 text-white' : 'border-slate-300 bg-white text-slate-700'}`}
            >
              {name ?? 'All destinations'}
            </button>
          ))}
        </div>
        {destinations.isPending && <Loading />}
        {destinations.isError && <ErrorNotice error={destinations.error} />}
        <div className="mt-6 grid gap-4 sm:grid-cols-2">
          {shown.map((destination) => (
            <DestinationCard
              key={destination.slug}
              destination={destination}
              selected={destination.slug === slug}
            />
          ))}
        </div>
        {destinations.data && shown.length === 0 && (
          <p className="py-8 text-center text-slate-500">No destinations match.</p>
        )}
      </div>
      {panelSlug && (
        <aside className={slug ? '' : 'hidden lg:block'} aria-label="Destination details">
          {slug && (
            <Link to="/destinations" className="mb-3 inline-block text-sm underline lg:hidden">
              ← All destinations
            </Link>
          )}
          <div className="lg:sticky lg:top-4 lg:max-h-[calc(100vh-2rem)] lg:overflow-y-auto">
            <DestinationPanel slug={panelSlug} />
          </div>
        </aside>
      )}
    </div>
  )
}
