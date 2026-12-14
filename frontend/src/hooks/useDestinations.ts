import { useQuery } from '@tanstack/react-query'
import { getJson } from '../services/apiClient'
import { destinationListSchema } from '../types/domain'

export function useDestinations() {
  return useQuery({
    queryKey: ['destinations'],
    queryFn: () => getJson('/api/v1/destinations', destinationListSchema),
    staleTime: 5 * 60_000,
  })
}
