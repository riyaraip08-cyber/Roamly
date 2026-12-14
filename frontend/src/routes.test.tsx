import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, render, screen } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { createMemoryRouter } from 'react-router'
import { RouterProvider } from 'react-router/dom'
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest'
import { routes } from './routes'

const server = setupServer()

beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
afterEach(() => {
  server.resetHandlers()
  cleanup()
})
afterAll(() => server.close())

function renderAt(path: string, response: () => Response) {
  server.use(http.get('http://localhost/api/v1/system/status', response))
  // No retry delay in tests.
  const client = new QueryClient({ defaultOptions: { queries: { retryDelay: 0 } } })
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={createMemoryRouter(routes, { initialEntries: [path] })} />
    </QueryClientProvider>,
  )
}

const statusWith = (flights: string) => () =>
  HttpResponse.json({ application: 'Roamly', providers: { flights } })

describe('routes', () => {
  it('says on the landing page that planning is not available yet', async () => {
    renderAt('/', statusWith('OFF'))

    expect(await screen.findByText('Not available')).toBeInTheDocument()
    expect(screen.getByText(/planning is not available yet/i)).toBeInTheDocument()
    expect(screen.queryByText(/demo mode/i)).not.toBeInTheDocument()
  })

  it('warns on every page when a provider serves demo data', async () => {
    renderAt('/missing', statusWith('DEMO'))

    expect(await screen.findByText(/demo mode/i)).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Page not found' })).toBeInTheDocument()
  })

  it('shows the error reference when the server fails', async () => {
    renderAt('/', () =>
      HttpResponse.json(
        { detail: 'An unexpected error occurred.', requestId: 'ref-12345' },
        { status: 500 },
      ),
    )

    expect(await screen.findByRole('alert')).toHaveTextContent('ref-12345')
  })

  it('rejects a response that does not match the contract', async () => {
    renderAt('/', statusWith('MAYBE'))

    expect(await screen.findByRole('alert')).toHaveTextContent('Cannot reach')
  })
})
