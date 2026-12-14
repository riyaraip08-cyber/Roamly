import { z } from 'zod'

/** Mirrors GET /api/v1/system/status (see API_CONTRACTS.md). */
export const systemStatusSchema = z.object({
  application: z.string(),
  providers: z.record(z.string(), z.enum(['LIVE', 'DEMO', 'OFF'])),
})

export type SystemStatus = z.infer<typeof systemStatusSchema>
export type ProviderMode = SystemStatus['providers'][string]
