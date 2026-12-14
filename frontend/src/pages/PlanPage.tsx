import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { DayCard, type DayActions } from '../components/DayCard'
import { ErrorNotice, Loading } from '../components/Feedback'
import { getJson, send } from '../services/apiClient'
import { activityListSchema, categories, tripListSchema, type Trip } from '../types/domain'
import { itinerarySchema, type Itinerary, type Settings } from '../types/itinerary'
import { categoryStyle } from '../utils/category'
import { formatMoney } from '../utils/format'

export function PlanPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const trips = useQuery({
    queryKey: ['trips'],
    queryFn: () => getJson('/api/v1/trips', tripListSchema),
  })

  if (trips.isPending) return <Loading />
  if (trips.isError) return <ErrorNotice error={trips.error} />
  const trip = id ? trips.data.find((candidate) => candidate.id === id) : trips.data[0]

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <h1 className="text-2xl font-bold">Itinerary</h1>
        {trips.data.length > 0 && (
          <label className="text-xs text-slate-500">
            Trip
            <select
              className="field text-sm"
              value={trip?.id ?? ''}
              onChange={(event) => void navigate(`/plan/${event.target.value}`)}
            >
              {trips.data.map((option) => (
                <option key={option.id} value={option.id}>
                  {option.title}
                </option>
              ))}
            </select>
          </label>
        )}
      </div>
      {trip ? (
        <Plan key={trip.id} trip={trip} />
      ) : (
        <p className="card">
          {id ? 'Trip not found.' : 'Save a trip first, then plan its days.'}{' '}
          <Link to="/trips/new" className="underline">
            New trip
          </Link>
        </p>
      )}
    </div>
  )
}

function Plan({ trip }: { trip: Trip }) {
  const queryClient = useQueryClient()
  const base = `/api/v1/trips/${trip.id}`
  const key = ['trips', trip.id, 'itinerary']
  const itinerary = useQuery({
    queryKey: key,
    queryFn: () => getJson(`${base}/itinerary`, itinerarySchema),
  })
  const store = (data: Itinerary) => queryClient.setQueryData(key, data)
  const reload = () => queryClient.invalidateQueries({ queryKey: key })
  const call = async (method: 'POST' | 'PUT', path: string, body?: unknown) =>
    itinerarySchema.parse(await send(method, `${base}/itinerary/${path}`, body))

  const generate = useMutation({
    mutationFn: (settings: Settings) => call('POST', 'generate', settings),
    onSuccess: store,
  })
  const regenerate = useMutation({
    mutationFn: (day: number) => call('POST', `days/${day}/regenerate`),
    onSuccess: store,
  })
  const edit = useMutation({
    mutationFn: ({ id, change }: { id: string; change: Parameters<DayActions['edit']>[1] }) =>
      call('PUT', `entries/${id}`, change),
    onSuccess: store,
  })
  const remove = useMutation({
    mutationFn: (id: string) => send('DELETE', `${base}/activities/${id}`),
    onSuccess: reload,
  })
  const add = useMutation({
    mutationFn: async (form: HTMLFormElement) => {
      const values = Object.fromEntries(new FormData(form))
      return activityListSchema.parse(
        await send('POST', `${base}/activities`, {
          ...values,
          dayNumber: Number(values.dayNumber),
          startTime: values.startTime || null,
        }),
      )
    },
    onSuccess: async (_, form) => {
      form.reset()
      await reload()
    },
  })

  if (itinerary.isPending) return <Loading />
  if (itinerary.isError) return <ErrorNotice error={itinerary.error} />
  const data = itinerary.data
  const dated = trip.nights !== null
  const busy = generate.isPending || regenerate.isPending || edit.isPending || remove.isPending
  const failure = generate.error ?? regenerate.error ?? edit.error ?? remove.error
  const warnings = generate.data?.warnings ?? regenerate.data?.warnings ?? []
  const generated = data.days.some((day) => day.stops.some((stop) => stop.generated))
  const actions: DayActions = {
    regenerate: (day) => regenerate.mutate(day),
    edit: (id, change) => edit.mutate({ id, change }),
    remove: (id) => remove.mutate(id),
    busy,
  }
  const days =
    data.days.length > 0
      ? data.days.map((day) => day.dayNumber)
      : Array.from({ length: (trip.nights ?? 0) + 1 }, (_, index) => index + 1)

  function onGenerate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const rate = (name: string) => (form.get(name) ? Number(form.get(name)) : null)
    generate.mutate({
      pace: form.get('pace') as Settings['pace'],
      transport: form.get('transport') as Settings['transport'],
      stayType: form.get('stayType') as Settings['stayType'],
      stayRate: rate('stayRate'),
      foodRate: rate('foodRate'),
      transportRate: rate('transportRate'),
    })
  }

  function onAdd(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    add.mutate(event.currentTarget)
  }

  const choice = (name: keyof Settings, label: string, options: [string, string][]) => (
    <label>
      {label}
      <select name={name} className="field" defaultValue={String(data.settings[name])}>
        {options.map(([value, text]) => (
          <option key={value} value={value}>
            {text}
          </option>
        ))}
      </select>
    </label>
  )
  const amount = (name: 'stayRate' | 'foodRate' | 'transportRate', label: string) => (
    <label>
      {label}
      <input
        name={name}
        type="number"
        min={0}
        step="0.01"
        className="field"
        defaultValue={data.settings[name] ?? ''}
      />
    </label>
  )

  return (
    <>
      {!dated ? (
        <p className="card">
          <Link to={`/trips/${trip.id}`} className="underline">
            Add start and end dates
          </Link>{' '}
          to generate an itinerary automatically.
        </p>
      ) : (
        <form onSubmit={onGenerate} className="card grid gap-3 text-sm sm:grid-cols-3">
          {choice('pace', 'Pace', [
            ['RELAXED', 'Relaxed'],
            ['BALANCED', 'Balanced'],
            ['PACKED', 'Packed'],
          ])}
          {choice('transport', 'Getting around', [
            ['TAXI', 'Taxi or cab'],
            ['PUBLIC', 'Public transport'],
            ['SELF_DRIVE', 'Driving myself'],
            ['WALK', 'Walking'],
          ])}
          {choice('stayType', 'Where you will stay', [
            ['HOTEL', 'Hotel'],
            ['HOMESTAY', 'Homestay'],
            ['HOSTEL', 'Hostel'],
            ['RESORT', 'Resort'],
          ])}
          {amount('stayRate', 'Your stay budget, ₹ per person per night')}
          {amount('foodRate', 'Your food budget, ₹ per person per day')}
          {amount('transportRate', 'Your local transport budget, ₹ per day')}
          <p className="text-xs text-slate-500 sm:col-span-3">
            The three amounts are your own estimates and are optional. Interests and travellers come
            from the trip. Places are picked by rules, not AI.
          </p>
          <div className="sm:col-span-3">
            <button type="submit" className="btn-primary" disabled={busy}>
              {generate.isPending
                ? 'Generating…'
                : generated
                  ? 'Generate again'
                  : 'Generate itinerary'}
            </button>
            {generated && (
              <span className="ml-3 text-xs text-slate-500">
                Stops you added or edited are kept.
              </span>
            )}
          </div>
        </form>
      )}
      {failure != null && <ErrorNotice error={failure} />}
      {warnings.map((warning) => (
        <p key={warning} className="rounded-lg border border-amber-300 bg-amber-50 p-3 text-sm">
          {warning}
        </p>
      ))}
      {data.days.some((day) => day.stops.length > 0) && (
        <div className="card text-sm">
          <p className="font-semibold">
            Known cost: {formatMoney(data.totals.known, 'INR')} for the group,{' '}
            {formatMoney(data.totals.knownPerPerson, 'INR')} per person
          </p>
          <p className="text-slate-600">
            {data.totals.budget ? `Your budget is ${formatMoney(data.totals.budget, 'INR')}. ` : ''}
            {data.totals.unknownCosts > 0
              ? `${data.totals.unknownCosts} costs are unknown, so the real total will be higher. Travel to the destination is not included.`
              : 'Travel to the destination is not included.'}
          </p>
        </div>
      )}
      <ol className="grid items-start gap-3 xl:grid-cols-2">
        {data.days.map((day) => (
          <DayCard
            key={day.dayNumber}
            day={day}
            tripId={trip.id}
            canRegenerate={dated && generated}
            actions={actions}
          />
        ))}
      </ol>
      {data.days.length > 0 && <p className="text-xs text-slate-500">{data.attribution}</p>}
      <form onSubmit={onAdd} className="card grid gap-3 text-sm sm:grid-cols-4">
        <h2 className="font-semibold sm:col-span-4">Add your own</h2>
        <label>
          Day
          <select name="dayNumber" className="field">
            {days.map((day) => (
              <option key={day} value={day}>
                Day {day}
              </option>
            ))}
          </select>
        </label>
        <label>
          Time (optional)
          <input name="startTime" type="time" className="field" />
        </label>
        <label>
          Type
          <select name="category" className="field" defaultValue="ACTIVITIES">
            {categories.map((category) => (
              <option key={category} value={category}>
                {categoryStyle[category].label}
              </option>
            ))}
          </select>
        </label>
        <label>
          Plan
          <input name="title" className="field" required maxLength={100} />
        </label>
        <label className="sm:col-span-3">
          Note (optional)
          <input name="note" className="field" maxLength={300} />
        </label>
        <button type="submit" className="btn-secondary self-end" disabled={add.isPending}>
          + Add to plan
        </button>
        {add.isError && (
          <div className="sm:col-span-4">
            <ErrorNotice error={add.error} />
          </div>
        )}
      </form>
    </>
  )
}
