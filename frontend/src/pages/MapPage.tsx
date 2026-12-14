import { lazy, Suspense, useCallback, useMemo, useState } from 'react'
import { Link } from 'react-router'
import { ErrorNotice, Loading } from '../components/Feedback'
import type { Place } from '../components/MapView'
import { useDestinations } from '../hooks/useDestinations'
import { straightLineKm } from '../utils/geo'

// The map library is large, so it is only fetched when this page opens.
const MapView = lazy(() => import('../components/MapView'))

export function MapPage() {
  const destinations = useDestinations()
  const [chosen, setChosen] = useState<string[]>([])
  const places = useMemo<Place[]>(
    () =>
      (destinations.data ?? []).flatMap(({ slug, name, latitude, longitude }) =>
        latitude === null || longitude === null ? [] : [{ slug, name, latitude, longitude }],
      ),
    [destinations.data],
  )
  const stops = useMemo(
    () => chosen.flatMap((slug) => places.filter((place) => place.slug === slug)),
    [chosen, places],
  )
  const toggle = useCallback(
    (slug: string) =>
      setChosen((current) =>
        current.includes(slug) ? current.filter((s) => s !== slug) : [...current, slug],
      ),
    [],
  )
  const legs = stops.slice(1).map((stop, index) => ({
    from: stops[index]!,
    to: stop,
    km: straightLineKm(stops[index]!, stop),
  }))
  const total = legs.reduce((sum, leg) => sum + leg.km, 0)
  const km = (value: number) => `${Math.round(value).toLocaleString('en-IN')} km`

  return (
    <div className="space-y-4">
      <h1 className="text-3xl font-bold">Map</h1>
      <p className="text-slate-600">
        Pick places in the order you would visit them. Distances are in a straight line, not by
        road.
      </p>
      {destinations.isPending && <Loading />}
      {destinations.isError && <ErrorNotice error={destinations.error} />}
      <div className="grid gap-4 lg:grid-cols-[18rem_minmax(0,1fr)]">
        <div className="space-y-4">
          {stops.length > 0 && (
            <section className="card">
              <h2 className="font-semibold">Your stops</h2>
              <ol className="mt-2 list-decimal space-y-1 pl-5 text-sm">
                {stops.map((stop) => (
                  <li key={stop.slug}>
                    <Link to={`/destinations/${stop.slug}`} className="underline">
                      {stop.name}
                    </Link>
                  </li>
                ))}
              </ol>
              {legs.length > 0 && (
                <ul className="mt-3 space-y-1 border-t border-slate-200 pt-3 text-sm text-slate-600">
                  {legs.map((leg) => (
                    <li key={leg.to.slug} className="flex justify-between gap-2">
                      <span>
                        {leg.from.name} → {leg.to.name}
                      </span>
                      <span className="shrink-0">{km(leg.km)}</span>
                    </li>
                  ))}
                  <li className="flex justify-between font-semibold text-slate-900">
                    <span>Total</span>
                    <span>{km(total)}</span>
                  </li>
                </ul>
              )}
              <button type="button" className="btn-secondary mt-3" onClick={() => setChosen([])}>
                Clear
              </button>
            </section>
          )}
          <ul className="card max-h-80 space-y-1 overflow-y-auto p-3 lg:max-h-[22rem]">
            {places.map((place) => (
              <li key={place.slug}>
                <button
                  type="button"
                  aria-pressed={chosen.includes(place.slug)}
                  onClick={() => toggle(place.slug)}
                  className={`w-full cursor-pointer rounded-lg px-3 py-1.5 text-left text-sm ${chosen.includes(place.slug) ? 'bg-teal-700 text-white' : 'hover:bg-slate-100'}`}
                >
                  {place.name}
                </button>
              </li>
            ))}
          </ul>
        </div>
        <Suspense fallback={<Loading />}>
          <MapView places={places} stops={stops} onToggle={toggle} />
        </Suspense>
      </div>
    </div>
  )
}
