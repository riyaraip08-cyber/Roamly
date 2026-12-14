import { useMutation } from '@tanstack/react-query'
import { useNavigate } from 'react-router'
import { send } from '../services/apiClient'
import { useSetAccount } from './useAccount'

export function useSignOut() {
  const setAccount = useSetAccount()
  const navigate = useNavigate()
  return useMutation({
    mutationFn: () => send('POST', '/api/v1/auth/logout'),
    onSuccess: async () => {
      await navigate('/')
      setAccount(null)
    },
  })
}
