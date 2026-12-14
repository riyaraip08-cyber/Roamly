import { useQuery } from '@tanstack/react-query'
import { lazy, Suspense, useMemo, useState, type FormEvent } from 'react'
import { z } from 'zod'
import { getJson } from '../services/apiClient'
import { spotSchema, type Day, type Stop } from '../types/itinerary'
import { categoryStyle } from '../utils/category'
import { formatDate, formatMoney } from '../utils/format'
import { ErrorNotice, Loading } from './Feedback'

const MapView = lazy(() => import('./MapView'))
const noToggle = () => {}

export interface DayActions {
  regenerate: (day: number) => void
  edit: (
    stopId: string,
    change: { title: string; startTime: string | null; placeId?: string },
  ) => void
  remove: (stopId: string) => void
  busy: boolean
}

const parts = ['Morning', 'Afternoon', 'Evening'] as const

function partOfDay(time: string | null) {
  if (time === null) return 'Any time'
  if (time < '12:00') return 'Morning'
  return time < '17:00' ? 'Afternoon' : 'Evening'
}

export function DayCard({
  day,
  tripId,
  canRegenerate,
  actions,
}: {
  day: Day
  tripId: string
  canRegenerate: boolean
  actions: DayActions
}) {
  const [mapOpen, setMapOpen] = useState(false)
  const places = useMemo(
    () =>
      day.stops.flatMap((stop) =>
        stop.place
          ? [
              {
                slug: stop.id,
                name: stop.place.name,
                latitude: stop.place.latitude,
                longitude: stop.place.longitude,
              },
            ]
          : [],
      ),
    [day.stops],
  )
  const groups = [...parts, 'Any time' as const]
    .map((part) => ({ part, stops: day.stops.filter((s) => partOfDay(s.startTime) === part) }))
    .filter((group) => group.stops.length > 0)

  return (
    <li className="rounded-2xl border border-slate-200 bg-white p-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="font-semibold">
          Day {day.dayNumber}
          {day.date && (
            <span className="font-normal text-slate-500"> · {formatDate(day.date)}</span>
          )}
        </h2>
        <div className="flex gap-2">
          {places.length > 0 && (
            <button
              type="button"
              className="btn-secondary"
              aria-expanded={mapOpen}
              onClick={() => setMapOpen(!mapOpen)}
            >
              {mapOpen ? 'Hide map' : 'Route map'}
            </button>
          )}
          {canRegenerate && (
            <button
              type="button"
              className="btn-secondary"
              disabled={actions.busy}
              onClick={() => actions.regenerate(day.dayNumber)}
            >
              Regenerate day {day.dayNumber}
            </button>
          )}
        </div>
      </div>
      <p className="mt-1 text-sm text-slate-500">
        Known cost for the group: {formatMoney(day.knownCost, 'INR')}
        {day.unknownCosts > 0 && ` · ${day.unknownCosts} costs unknown`}
      </p>
      {mapOpen && (
        <div className="mt-3">
          <Suspense fallback={<Loading />}>
            <MapView places={places} stops={places} onToggle={noToggle} fit className="h-72" />
          </Suspense>
          <p className="mt-1 text-xs text-slate-500">
            Straight lines between stops in order, not the road route.
          </p>
        </div>
      )}
      {groups.length === 0 && <p className="mt-3 text-sm text-slate-400">Nothing planned.</p>}
      {groups.map((group) => (
        <section key={group.part} className="mt-4">
          <h3 className="text-xs font-semibold tracking-wide text-teal-800 uppercase">
            {group.part}
          </h3>
          <ul className="mt-2 space-y-2">
            {group.stops.map((stop) => (
              <StopRow key={stop.id} stop={stop} tripId={tripId} actions={actions} />
            ))}
          </ul>
        </section>
      ))}
    </li>
  )
}

function cost(stop: Stop) {
  if (stop.category === 'FOOD' || !stop.place) return null
  if (stop.costPerPerson === null) {
    return stop.place.listedFee ? `Listed fee: ${stop.place.listedFee}` : 'Entry fee unknown'
  }
  return Number(stop.costPerPerson) === 0
    ? 'Free (listed)'
    : `${formatMoney(stop.costPerPerson, 'INR')} per person (listed)`
}

function StopRow({ stop, tripId, actions }: { stop: Stop; tripId: string; actions: DayActions }) {
  const [mode, setMode] = useState<'view' | 'edit' | 'replace'>('view')
  const { place } = stop
  const facts = [
    stop.durationMinutes && `${stop.durationMinutes} min`,
    place && place.category.toLowerCase().replace('_', ' '),
    place?.cuisine?.replaceAll(';', ', ').replaceAll('_', ' '),
    cost(stop),
  ].filter(Boolean)

  function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    actions.edit(stop.id, {
      title: String(form.get('title')),
      startTime: String(form.get('startTime')) || null,
    })
    setMode('view')
  }

  return (
    <li className="rounded-xl bg-slate-50 p-3 text-sm">
      {stop.legKm !== null && (
        <p className="mb-1.5 text-xs text-slate-500">
          ↓ about {stop.legKm} km, {stop.legMinutes} min
        </p>
      )}
      <div className="flex items-start gap-2">
        <svg viewBox="0 0 10 10" className="mt-1.5 size-2 shrink-0" aria-hidden="true">
          <circle cx="5" cy="5" r="5" fill={categoryStyle[stop.category].colour} />
        </svg>
        <div className="min-w-0 flex-1">
          <p className="font-medium break-words">
            <span className="mr-2 text-slate-500">{stop.startTime ?? '--:--'}</span>
            {stop.title}
          </p>
          {facts.length > 0 && <p className="text-xs text-slate-500">{facts.join(' · ')}</p>}
          {place && (
            <p className="text-xs text-slate-500">
              {place.openingHours ? `Listed hours: ${place.openingHours} · ` : 'Hours unknown · '}
              <a
                className="underline"
                href={`https://www.openstreetmap.org/?mlat=${place.latitude}&mlon=${place.longitude}#map=16/${place.latitude}/${place.longitude}`}
                target="_blank"
                rel="noreferrer"
              >
                {place.latitude.toFixed(4)}, {place.longitude.toFixed(4)}
              </a>
            </p>
          )}
          {stop.note && <p className="mt-1 text-xs text-slate-600">{stop.note}</p>}
          <div className="mt-1.5 flex gap-3 text-xs">
            <button
              type="button"
              className="cursor-pointer text-teal-800 underline"
              aria-label={`Edit ${stop.title}`}
              onClick={() => setMode(mode === 'edit' ? 'view' : 'edit')}
            >
              Edit
            </button>
            <button
              type="button"
              className="cursor-pointer text-teal-800 underline"
              aria-label={`Replace ${stop.title}`}
              onClick={() => setMode(mode === 'replace' ? 'view' : 'replace')}
            >
              Replace
            </button>
            <button
              type="button"
              className="cursor-pointer text-red-700 underline"
              aria-label={`Remove ${stop.title}`}
              disabled={actions.busy}
              onClick={() => actions.remove(stop.id)}
            >
              Remove
            </button>
          </div>
        </div>
      </div>
      {mode === 'edit' && (
        <form onSubmit={save} className="mt-2 flex flex-wrap items-end gap-2">
          <label className="text-xs">
            Time
            <input
              name="startTime"
              type="time"
              className="field"
              defaultValue={stop.startTime ?? ''}
            />
          </label>
          <label className="min-w-40 flex-1 text-xs">
            Title
            <input
              name="title"
              className="field"
              required
              maxLength={100}
              defaultValue={stop.title}
            />
          </label>
          <button type="submit" className="btn-primary">
            Save
          </button>
        </form>
      )}
      {mode === 'replace' && (
        <Alternatives
          tripId={tripId}
          stop={stop}
          onChoose={(placeId, name) => {
            actions.edit(stop.id, { title: name, startTime: stop.startTime, placeId })
            setMode('view')
          }}
        />
      )}
    </li>
  )
}

function Alternatives({
  tripId,
  stop,
  onChoose,
}: {
  tripId: string
  stop: Stop
  onChoose: (placeId: string, name: string) => void
}) {
  const query = useQuery({
    queryKey: ['trips', tripId, 'alternatives', stop.id, stop.place?.id],
    queryFn: () =>
      getJson(
        `/api/v1/trips/${tripId}/itinerary/entries/${stop.id}/alternatives`,
        z.array(spotSchema),
      ),
  })
  if (query.isPending) return <Loading />
  if (query.isError) return <ErrorNotice error={query.error} />
  if (query.data.length === 0) return <p className="mt-2 text-xs">No other places found.</p>
  return (
    <ul className="mt-2 divide-y divide-slate-200 rounded-lg border border-slate-200 bg-white">
      {query.data.map((spot) => (
        <li key={spot.id}>
          <button
            type="button"
            className="w-full cursor-pointer px-3 py-1.5 text-left text-xs hover:bg-teal-50"
            onClick={() => onChoose(spot.id, spot.name)}
          >
            {spot.name}{' '}
            <span className="text-slate-500">
              · {spot.category.toLowerCase().replace('_', ' ')}
            </span>
          </button>
        </li>
      ))}
    </ul>
  )
}
