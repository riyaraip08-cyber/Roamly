import { z } from 'zod'

/** The backend's RFC 9457 error body. */
const problemSchema = z.object({
  detail: z.string().optional(),
  requestId: z.string().optional(),
})

export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
    readonly requestId?: string,
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

/** GETs a JSON resource and checks it against the expected shape. */
export async function getJson<T>(path: string, schema: z.ZodType<T>): Promise<T> {
  const response = await fetch(new URL(path, window.location.origin), {
    headers: { Accept: 'application/json' },
  })
  if (!response.ok) {
    throw await toApiError(response)
  }
  return schema.parse(await response.json())
}

async function toApiError(response: Response): Promise<ApiError> {
  const body: unknown = await response.json().catch(() => null)
  const problem = problemSchema.safeParse(body)
  return new ApiError(
    (problem.success && problem.data.detail) || `Request failed with status ${response.status}`,
    response.status,
    problem.success ? problem.data.requestId : undefined,
  )
}
