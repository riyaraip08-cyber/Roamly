import { z } from 'zod'

/** The backend's RFC 9457 error body. */
const problemSchema = z.object({
  detail: z.string().optional(),
  requestId: z.string().optional(),
  errors: z.array(z.object({ field: z.string(), message: z.string() })).optional(),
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
  const response = await fetch(url(path), { headers: { Accept: 'application/json' } })
  if (!response.ok) {
    throw await toApiError(response)
  }
  return schema.parse(await response.json())
}

/** Changes data. The server requires the CSRF token from its cookie to be echoed in a header. */
export async function send(
  method: 'POST' | 'PUT' | 'DELETE',
  path: string,
  body?: unknown,
): Promise<unknown> {
  const response = await fetch(url(path), {
    method,
    headers: {
      Accept: 'application/json',
      'X-XSRF-TOKEN': await csrfToken(),
      ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
    },
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  if (!response.ok) {
    throw await toApiError(response)
  }
  return response.status === 204 ? undefined : response.json()
}

async function csrfToken(): Promise<string> {
  if (!readCookie('XSRF-TOKEN')) {
    await fetch(url('/api/v1/csrf'))
  }
  return readCookie('XSRF-TOKEN') ?? ''
}

function readCookie(name: string): string | undefined {
  return document.cookie
    .split('; ')
    .find((entry) => entry.startsWith(`${name}=`))
    ?.slice(name.length + 1)
}

function url(path: string): URL {
  return new URL(path, window.location.origin)
}

async function toApiError(response: Response): Promise<ApiError> {
  const body: unknown = await response.json().catch(() => null)
  const problem = problemSchema.safeParse(body)
  const data = problem.success ? problem.data : {}
  const fields = data.errors?.map((error) => `${error.field}: ${error.message}`).join('; ')
  return new ApiError(
    fields || data.detail || `Request failed with status ${response.status}`,
    response.status,
    data.requestId,
  )
}
