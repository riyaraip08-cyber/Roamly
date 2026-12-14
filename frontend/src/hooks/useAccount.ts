import { useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiError, getJson } from '../services/apiClient'
import { profileSchema, type Profile } from '../types/domain'

/** The signed-in user, or null for a guest. */
export function useAccount() {
  return useQuery({
    queryKey: ['me'],
    queryFn: async (): Promise<Profile | null> => {
      try {
        return await getJson('/api/v1/me', profileSchema)
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) return null
        throw error
      }
    },
    staleTime: 60_000,
  })
}

/** Drops everything cached for the previous user before recording the new one. */
export function useSetAccount() {
  const queryClient = useQueryClient()
  return (profile: Profile | null) => {
    queryClient.removeQueries({ predicate: (query) => query.queryKey[0] === 'trips' })
    queryClient.setQueryData(['me'], profile)
  }
}
