import { useInfiniteQuery, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { EmptyState, ErrorNotice, Loading } from '../components/Feedback'
import { getJson, send } from '../services/apiClient'
import { areaSchema, placePageSchema, type Area, type AreaPlace } from '../types/area'
import { formatDate } from '../utils/format'

const POLL_MS = 3000

const categoryNames: Record<string, string> = {
  BEACH: 'Beaches',
  WATERFALL: 'Waterfalls',
  VIEWPOINT: 'Viewpoints',
  NATURE: 'Nature',
  WILDLIFE: 'Wildlife',
  HERITAGE: 'Heritage',
  SPIRITUAL: 'Places of worship',
  MUSEUM: 'Museums and galleries',
  PARK: 'Parks and attractions',
  RESTAURANT: 'Restaurants',
  CAFE: 'Cafés',
}

function Chip({
  pressed,
  onClick,
  children,
}: {
  pressed: boolean
  onClick: () => void
  children: React.ReactNode
}) {
  return (
    <button
      type="button"
      aria-pressed={pressed}
      onClick={onClick}
      className={`cursor-pointer rounded-full border px-3 py-1 text-sm ${pressed ? 'border-primary bg-primary text-on-primary' : 'border-line-strong bg-surface text-ink'}`}
    >
      {children}
    </button>
  )
}

function PlaceCard({ place }: { place: AreaPlace }) {
  return (
    <li className="card">
      <h2 className="font-semibold">{place.name}</h2>
      <p className="text-sm text-subtle">
        {categoryNames[place.category] ?? place.category} · {place.region}
      </p>
      <dl className="mt-2 space-y-0.5 text-sm">
        {place.cuisine && <Fact term="Cuisine" value={place.cuisine.replaceAll(';', ', ')} />}
        {place.openingHours && <Fact term="Hours (listed)" value={place.openingHours} />}
        {place.free && <Fact term="Entry" value="Free (as listed)" />}
        {place.listedFee && <Fact term="Fee (listed)" value={place.listedFee} />}
      </dl>
      <p className="mt-3 flex flex-wrap gap-x-4 text-sm">
        <a href={place.sourceUrl} className="underline" target="_blank" rel="noreferrer">
          OpenStreetMap
        </a>
        {place.website && (
          <a href={place.website} className="underline" target="_blank" rel="noreferrer nofollow">
            Website
          </a>
        )}
      </p>
    </li>
  )
}

function Fact({ term, value }: { term: string; value: string }) {
  return (
    <div className="flex gap-1">
      <dt className="shrink-0 text-subtle">{term}:</dt>
      <dd className="min-w-0 break-words">{value}</dd>
    </div>
  )
}

function Places({ area }: { area: Area }) {
  const [regionId, setRegionId] = useState<string | null>(null)
  const [category, setCategory] = useState<string | null>(null)

  const shownRegions = area.regions.filter((region) => !regionId || region.id === regionId)
  const counts = new Map<string, number>()
  for (const region of shownRegions) {
    for (const [name, count] of Object.entries(region.categories)) {
      counts.set(name, (counts.get(name) ?? 0) + count)
    }
  }
  const stored = area.regions
    .flatMap((region) => Object.values(region.categories))
    .reduce((sum, count) => sum + count, 0)

  const places = useInfiniteQuery({
    // The stored count changes as regions arrive, which reloads the list.
    queryKey: ['areas', area.id, 'places', regionId, category, stored],
    queryFn: ({ pageParam }) => {
      const query = new URLSearchParams({ page: String(pageParam) })
      if (regionId) query.set('region', regionId)
      if (category) query.set('category', category)
      return getJson(`/api/v1/areas/${area.id}/places?${query}`, placePageSchema)
    },
    initialPageParam: 0,
    getNextPageParam: (last, pages) => (last.more ? pages.length : undefined),
  })
  const items = places.data?.pages.flatMap((page) => page.items) ?? []
  const total = places.data?.pages[0]?.total

  return (
    <>
      <div className="flex flex-wrap gap-2" role="group" aria-label="Filter by region">
        <Chip pressed={!regionId} onClick={() => setRegionId(null)}>
          All regions
        </Chip>
        {area.regions.map((region) => (
          <Chip
            key={region.id}
            pressed={regionId === region.id}
            onClick={() => setRegionId(region.id)}
          >
            {region.name}
          </Chip>
        ))}
      </div>
      <div className="flex flex-wrap gap-2" role="group" aria-label="Filter by type">
        <Chip pressed={!category} onClick={() => setCategory(null)}>
          All types
        </Chip>
        {Object.entries(categoryNames)
          .filter(([name]) => counts.has(name) || category === name)
          .map(([name, label]) => (
            <Chip key={name} pressed={category === name} onClick={() => setCategory(name)}>
              {label} ({counts.get(name) ?? 0})
            </Chip>
          ))}
      </div>
      {places.isPending && <Loading />}
      {places.isError && <ErrorNotice error={places.error} />}
      {total === 0 && (
        <EmptyState title="Nothing listed here">Try another region or type.</EmptyState>
      )}
      {total !== undefined && total > 0 && (
        <p className="text-sm text-subtle">
          Showing {items.length} of {total} places, best documented first.
        </p>
      )}
      <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {items.map((place) => (
          <PlaceCard key={place.id} place={place} />
        ))}
      </ul>
      {places.hasNextPage && (
        <button
          type="button"
          className="btn-secondary"
          onClick={() => void places.fetchNextPage()}
          disabled={places.isFetchingNextPage}
        >
          Show more
        </button>
      )}
    </>
  )
}

export function ExplorePage() {
  const { slug = '' } = useParams()
  // Asking again is safe: the server starts a fetch only when data is missing or old.
  const area = useQuery({
    queryKey: ['areas', 'explore', slug],
    queryFn: async () =>
      areaSchema.parse(await send('POST', '/api/v1/areas', { destination: slug })),
    refetchInterval: (query) => {
      const status = query.state.data?.status
      return status === 'PENDING' || status === 'FETCHING' ? POLL_MS : false
    },
  })
  const data = area.data
  const loading = data?.status === 'PENDING' || data?.status === 'FETCHING'

  return (
    <div className="space-y-4">
      <Link to={`/destinations/${slug}`} className="text-sm text-accent underline">
        ← Back to the destination
      </Link>
      <h1 className="font-display text-3xl">{data ? `Explore ${data.name}` : 'Explore'}</h1>
      {area.isPending && <Loading />}
      {area.isError && <ErrorNotice error={area.error} />}
      {loading && (
        <p role="status" className="rounded-lg bg-sage px-4 py-3 text-sm">
          Collecting places from OpenStreetMap, one region at a time. This uses free public servers
          and can take several minutes. Regions appear as they arrive.
        </p>
      )}
      {data?.status === 'FAILED' && (
        <div role="alert" className="rounded-lg bg-warning-soft px-4 py-3 text-sm">
          <p>The map servers did not answer in full, so the list is not complete.</p>
          <button type="button" className="btn-secondary mt-2" onClick={() => void area.refetch()}>
            Try again
          </button>
          <p className="mt-1 text-subtle">A new attempt starts five minutes after the last one.</p>
        </div>
      )}
      {data && data.regions.length > 0 && <Places area={data} />}
      {data?.status === 'READY' && data.regions.length === 0 && (
        <EmptyState title="Nothing listed here">No places were found inside this area.</EmptyState>
      )}
      {data && (
        <p className="text-xs text-subtle">
          {data.attribution}
          {data.fetchedOn && ` Retrieved ${formatDate(data.fetchedOn)}.`}
        </p>
      )}
    </div>
  )
}
