import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { ErrorNotice, Loading } from '../components/Feedback'
import { TripForm } from '../components/TripForm'
import { useDestinations } from '../hooks/useDestinations'
import { getJson, send } from '../services/apiClient'
import { tripSchema, type Trip, type TripInput } from '../types/domain'
import { formatDate, formatMoney } from '../utils/format'

function Fact({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-xs font-medium tracking-wide text-slate-500 uppercase">{label}</dt>
      <dd className="mt-0.5 font-medium">{value}</dd>
    </div>
  )
}

function Summary({ trip, destinationName }: { trip: Trip; destinationName: string }) {
  const money = (amount: string | null) => (amount ? formatMoney(amount, trip.currency) : 'Not set')
  return (
    <div className="card">
      <dl className="grid gap-4 sm:grid-cols-3">
        <Fact label="From" value={trip.origin} />
        <Fact label="To" value={destinationName} />
        <Fact label="Travellers" value={String(trip.travelerCount)} />
        <Fact
          label="Dates"
          value={
            trip.startDate && trip.endDate
              ? `${formatDate(trip.startDate)} – ${formatDate(trip.endDate)}`
              : 'Not set'
          }
        />
        <Fact label="Nights" value={trip.nights === null ? 'Not set' : String(trip.nights)} />
        <Fact label="Interests" value={trip.interests.join(', ') || 'Not set'} />
        <Fact label="Total budget" value={money(trip.budgetTotal)} />
        <Fact label="Per person" value={money(trip.budgetPerPerson)} />
      </dl>
      {trip.notes && <p className="mt-4 whitespace-pre-line text-slate-700">{trip.notes}</p>}
    </div>
  )
}

export function TripPage() {
  const { id = '' } = useParams()
  const [mode, setMode] = useState<'view' | 'edit' | 'delete'>('view')
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const destinations = useDestinations()
  const path = `/api/v1/trips/${encodeURIComponent(id)}`
  const trip = useQuery({ queryKey: ['trips', id], queryFn: () => getJson(path, tripSchema) })

  const update = useMutation({
    mutationFn: async (input: TripInput) => tripSchema.parse(await send('PUT', path, input)),
    onSuccess: async (saved) => {
      queryClient.setQueryData(['trips', id], saved)
      await queryClient.invalidateQueries({ queryKey: ['trips'], exact: true })
      setMode('view')
    },
  })
  const remove = useMutation({
    mutationFn: () => send('DELETE', path),
    onSuccess: async () => {
      await navigate('/trips', { replace: true })
      queryClient.removeQueries({ queryKey: ['trips'] })
    },
  })

  if (trip.isPending || destinations.isPending) return <Loading />
  if (trip.isError) return <ErrorNotice error={trip.error} />
  if (destinations.isError) return <ErrorNotice error={destinations.error} />
  const destinationName =
    destinations.data.find((destination) => destination.slug === trip.data.destinationSlug)?.name ??
    trip.data.destinationSlug

  return (
    <div className="mx-auto max-w-3xl space-y-4">
      <Link to="/trips" className="text-sm text-teal-800 underline">
        ← My trips
      </Link>
      <h1 className="text-3xl font-bold">{trip.data.title}</h1>
      {mode === 'edit' ? (
        <>
          <TripForm
            destinations={destinations.data}
            trip={trip.data}
            submitLabel="Save changes"
            pending={update.isPending}
            error={update.error}
            onSubmit={update.mutate}
          />
          <button type="button" className="btn-secondary" onClick={() => setMode('view')}>
            Cancel
          </button>
        </>
      ) : (
        <>
          <Summary trip={trip.data} destinationName={destinationName} />
          <p className="rounded-lg border border-teal-200 bg-teal-50 p-3 text-sm text-teal-900">
            Generate a day-by-day itinerary from this trip, then edit any stop.
          </p>
          {mode === 'delete' ? (
            <div className="card space-y-3 border-red-200">
              <p>Delete this trip? This cannot be undone.</p>
              {remove.isError && <ErrorNotice error={remove.error} />}
              <div className="flex gap-2">
                <button
                  type="button"
                  className="btn-danger"
                  onClick={() => remove.mutate()}
                  disabled={remove.isPending}
                >
                  Delete trip
                </button>
                <button type="button" className="btn-secondary" onClick={() => setMode('view')}>
                  Keep it
                </button>
              </div>
            </div>
          ) : (
            <div className="flex flex-wrap gap-2">
              <Link to={`/plan/${id}`} className="btn-primary">
                Itinerary
              </Link>
              <Link to={`/budget/${id}`} className="btn-secondary">
                Budget & expenses
              </Link>
              <button type="button" className="btn-secondary" onClick={() => setMode('edit')}>
                Edit
              </button>
              <button type="button" className="btn-secondary" onClick={() => setMode('delete')}>
                Delete
              </button>
            </div>
          )}
        </>
      )}
    </div>
  )
}
