import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useSearchParams } from 'react-router'
import { ErrorNotice, Loading } from '../components/Feedback'
import { TripForm } from '../components/TripForm'
import { useDestinations } from '../hooks/useDestinations'
import { send } from '../services/apiClient'
import { tripSchema, type TripInput } from '../types/domain'

export function NewTripPage() {
  const [params] = useSearchParams()
  const destinations = useDestinations()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const create = useMutation({
    mutationFn: async (input: TripInput) =>
      tripSchema.parse(await send('POST', '/api/v1/trips', input)),
    onSuccess: async (trip) => {
      await queryClient.invalidateQueries({ queryKey: ['trips'] })
      await navigate(`/trips/${trip.id}`)
    },
  })

  return (
    <div className="mx-auto max-w-2xl">
      <h1 className="font-display mb-4 text-3xl">New trip</h1>
      {destinations.isPending && <Loading />}
      {destinations.isError && <ErrorNotice error={destinations.error} />}
      {destinations.data && (
        <TripForm
          destinations={destinations.data}
          initialDestination={params.get('destination') ?? undefined}
          submitLabel="Save trip"
          pending={create.isPending}
          error={create.error}
          onSubmit={create.mutate}
        />
      )}
    </div>
  )
}
