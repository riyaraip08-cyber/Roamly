import { systemStatusSchema, type SystemStatus } from '../types/system'
import { getJson } from './apiClient'

export function fetchSystemStatus(): Promise<SystemStatus> {
  return getJson('/api/v1/system/status', systemStatusSchema)
}
