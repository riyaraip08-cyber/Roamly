import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { ErrorNotice, Loading } from '../components/Feedback'
import { useDestinations } from '../hooks/useDestinations'
import { getJson } from '../services/apiClient'
import { tripListSchema } from '../types/domain'
import { formatDate, formatMoney } from '../utils/format'

export function TripsPage() {
  const trips = useQuery({
    queryKey: ['trips'],
    queryFn: () => getJson('/api/v1/trips', tripListSchema),
  })
  const destinations = useDestinations()
  const nameOf = (slug: string) =>
    destinations.data?.find((destination) => destination.slug === slug)?.name ?? slug

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-3xl font-bold">My trips</h1>
        <Link to="/trips/new" className="btn-primary">
          New trip
        </Link>
      </div>
      {trips.isPending && <Loading />}
      {trips.isError && <ErrorNotice error={trips.error} />}
      {trips.data?.length === 0 && (
        <div className="card mt-6 text-center">
          <p className="text-slate-600">You have not saved any trips yet.</p>
          <Link to="/destinations" className="mt-3 inline-block text-teal-800 underline">
            Find somewhere to go
          </Link>
        </div>
      )}
      <ul className="mt-6 grid gap-4 sm:grid-cols-2">
        {trips.data?.map((trip) => (
          <li key={trip.id}>
            <Link to={`/trips/${trip.id}`} className="card block h-full hover:shadow-md">
              <h2 className="text-lg font-semibold">{trip.title}</h2>
              <p className="text-sm text-slate-600">
                {trip.origin} → {nameOf(trip.destinationSlug)}
              </p>
              <p className="mt-2 text-sm text-slate-500">
                {trip.startDate && trip.endDate
                  ? `${formatDate(trip.startDate)} – ${formatDate(trip.endDate)}`
                  : 'Dates not set'}
                {' · '}
                {trip.travelerCount} {trip.travelerCount === 1 ? 'traveller' : 'travellers'}
              </p>
              {trip.budgetTotal && (
                <p className="mt-1 text-sm text-slate-500">
                  Budget {formatMoney(trip.budgetTotal, trip.currency)}
                </p>
              )}
            </Link>
          </li>
        ))}
      </ul>
    </>
  )
}
