import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { createMemoryRouter } from 'react-router'
import { RouterProvider } from 'react-router/dom'
import { afterAll, afterEach, beforeAll, describe, expect, it } from 'vitest'
import { routes } from './routes'

const server = setupServer()
const api = (path: string) => `http://localhost/api/v1${path}`
const statusWith = (flights: string) =>
  http.get(api('/system/status'), () =>
    HttpResponse.json({ application: 'Roamly', providers: { flights } }),
  )
const guest = http.get(api('/me'), () => new HttpResponse(null, { status: 401 }))
const signedIn = http.get(api('/me'), () =>
  HttpResponse.json({
    email: 'asha@example.com',
    displayName: 'Asha',
    role: 'TRAVELER',
    createdAt: '2026-12-14T00:00:00Z',
  }),
)
const goa = {
  slug: 'goa',
  name: 'Goa',
  state: 'Goa',
  explorable: true,
  tags: ['beaches'],
  latitude: 15.4989,
  longitude: 73.8278,
  summary: 'A state on the west coast.',
  source: {
    name: 'Wikivoyage',
    url: 'https://en.wikivoyage.org/wiki/Goa',
    licence: 'CC BY-SA 4.0',
    retrievedOn: '2026-12-14',
    confidence: 'MEDIUM',
  },
}
const catalogue = http.get(api('/destinations'), () => HttpResponse.json([goa]))

beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
afterEach(() => {
  server.resetHandlers()
  cleanup()
  document.cookie = 'XSRF-TOKEN=; max-age=0'
})
afterAll(() => server.close())

function renderAt(path: string, ...handlers: Parameters<typeof server.use>) {
  server.use(...handlers)
  // No retry delay in tests.
  const client = new QueryClient({ defaultOptions: { queries: { retryDelay: 0 } } })
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={createMemoryRouter(routes, { initialEntries: [path] })} />
    </QueryClientProvider>,
  )
}

describe('routes', () => {
  it('offers itinerary generation on the landing page', async () => {
    renderAt('/', guest, statusWith('OFF'), catalogue)

    expect(screen.getByText(/generate a day-by-day itinerary/i)).toBeInTheDocument()
    expect(screen.queryByText(/demo mode/i)).not.toBeInTheDocument()
  })

  it('warns on every page when a provider serves demo data', async () => {
    renderAt('/missing', guest, statusWith('DEMO'))

    expect(await screen.findByText(/demo mode/i)).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Page not found' })).toBeInTheDocument()
  })

  it('shows the error reference when the server fails', async () => {
    renderAt(
      '/status',
      guest,
      http.get(api('/system/status'), () =>
        HttpResponse.json(
          { detail: 'An unexpected error occurred.', requestId: 'ref-12345' },
          { status: 500 },
        ),
      ),
    )

    expect(await screen.findByRole('alert')).toHaveTextContent('ref-12345')
  })

  it('rejects a response that does not match the contract', async () => {
    renderAt('/status', guest, statusWith('MAYBE'))

    expect(await screen.findByRole('alert')).toHaveTextContent('Cannot reach')
  })

  it('shows where a destination description came from', async () => {
    renderAt(
      '/destinations/goa',
      guest,
      statusWith('OFF'),
      catalogue,
      http.get(api('/destinations/goa'), () => HttpResponse.json({ destination: goa, bases: [] })),
    )

    expect(await screen.findByRole('link', { name: 'Wikivoyage' })).toHaveAttribute(
      'href',
      goa.source.url,
    )
    expect(screen.getByText(/CC BY-SA 4.0\. Retrieved/)).toBeInTheDocument()
  })

  it('sends guests from their trips to the sign-in page', async () => {
    renderAt('/trips', guest, statusWith('OFF'))

    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
  })

  it('signs in with the CSRF token and returns to the requested page', async () => {
    document.cookie = 'XSRF-TOKEN=token-1'
    let sentToken: string | null = null
    renderAt(
      '/trips',
      guest,
      statusWith('OFF'),
      catalogue,
      http.post(api('/auth/login'), ({ request }) => {
        sentToken = request.headers.get('X-XSRF-TOKEN')
        return HttpResponse.json({
          email: 'asha@example.com',
          displayName: 'Asha',
          role: 'TRAVELER',
          createdAt: '2026-12-14T00:00:00Z',
        })
      }),
      http.get(api('/trips'), () => HttpResponse.json([])),
    )

    fireEvent.change(await screen.findByLabelText('Email'), {
      target: { value: 'asha@example.com' },
    })
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'a-long-password' } })
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByText('No trips yet')).toBeInTheDocument()
    expect(sentToken).toBe('token-1')
  })

  it('lists saved trips with the computed budget', async () => {
    renderAt(
      '/trips',
      signedIn,
      statusWith('OFF'),
      catalogue,
      http.get(api('/trips'), () =>
        HttpResponse.json([
          {
            id: '1',
            title: 'Beach week',
            origin: 'Pune',
            destinationSlug: 'goa',
            startDate: null,
            endDate: null,
            nights: null,
            travelerCount: 4,
            budgetAmount: '25000.00',
            budgetScope: 'PER_PERSON',
            budgetTotal: '100000.00',
            budgetPerPerson: '25000.00',
            currency: 'INR',
            interests: [],
            notes: null,
            version: 0,
          },
        ]),
      ),
    )

    expect(await screen.findByText('Beach week')).toBeInTheDocument()
    expect(screen.getByText('Budget ₹1,00,000')).toBeInTheDocument()
  })

  it('totals expenses on the budget page and adds one', async () => {
    document.cookie = 'XSRF-TOKEN=token-1'
    const trip = {
      id: '1',
      title: 'Beach week',
      origin: 'Pune',
      destinationSlug: 'goa',
      startDate: null,
      endDate: null,
      nights: null,
      travelerCount: 1,
      budgetAmount: '1000.00',
      budgetScope: 'TOTAL',
      budgetTotal: '1000.00',
      budgetPerPerson: '1000.00',
      currency: 'INR',
      interests: [],
      notes: null,
      version: 0,
    }
    const empty = {
      currency: 'INR',
      budget: '1000.00',
      spent: '0.00',
      remaining: '1000.00',
      categories: [],
      expenses: [],
    }
    let sent: unknown = null
    renderAt(
      '/budget',
      signedIn,
      statusWith('OFF'),
      http.get(api('/trips'), () => HttpResponse.json([trip])),
      http.get(api('/trips/1/budget'), () => HttpResponse.json(empty)),
      http.post(api('/trips/1/expenses'), async ({ request }) => {
        sent = await request.json()
        return HttpResponse.json(
          {
            ...empty,
            spent: '250.00',
            remaining: '750.00',
            categories: [{ category: 'TRAVEL', amount: '250.00' }],
            expenses: [
              {
                id: 'e1',
                category: 'TRAVEL',
                label: 'Bus',
                amount: '250.00',
                spentOn: '2026-12-14',
              },
            ],
          },
          { status: 201 },
        )
      }),
    )

    fireEvent.change(await screen.findByLabelText('What was it?'), { target: { value: 'Bus' } })
    fireEvent.change(screen.getByLabelText('Amount (₹)'), { target: { value: '250' } })
    fireEvent.click(screen.getByRole('button', { name: '+ Add expense' }))

    expect(await screen.findByText('25%')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Remove Bus' })).toBeInTheDocument()
    expect(sent).toMatchObject({ label: 'Bus', amount: '250', category: 'TRAVEL' })
  })

  const hills = {
    id: '1',
    title: 'Hills',
    origin: 'Pune',
    destinationSlug: 'goa',
    startDate: '2027-01-10',
    endDate: '2027-01-11',
    nights: 1,
    travelerCount: 2,
    budgetAmount: null,
    budgetScope: null,
    budgetTotal: null,
    budgetPerPerson: null,
    currency: 'INR',
    interests: [],
    notes: null,
    version: 0,
  }
  const settings = {
    pace: 'BALANCED',
    transport: 'TAXI',
    stayType: 'HOTEL',
    stayRate: null,
    foodRate: null,
    transportRate: null,
  }
  const emptyPlan = {
    settings,
    days: [],
    totals: { known: '0.00', knownPerPerson: '0.00', budget: null, unknownCosts: 0 },
    warnings: [],
    attribution: 'Places from test data.',
  }
  const stop = {
    id: 's1',
    startTime: '09:00',
    category: 'ACTIVITIES',
    title: 'Test viewpoint',
    note: null,
    durationMinutes: 45,
    generated: true,
    place: {
      id: 'p1',
      name: 'Test viewpoint',
      category: 'VIEWPOINT',
      latitude: 15.5,
      longitude: 73.8,
      openingHours: null,
      listedFee: null,
      cuisine: null,
    },
    legKm: null,
    legMinutes: null,
    costPerPerson: null,
  }

  it('generates an itinerary and shows what is unknown', async () => {
    document.cookie = 'XSRF-TOKEN=token-1'
    let sent: unknown = null
    renderAt(
      '/plan',
      signedIn,
      statusWith('OFF'),
      http.get(api('/trips'), () => HttpResponse.json([hills])),
      http.get(api('/trips/1/itinerary'), () => HttpResponse.json(emptyPlan)),
      http.post(api('/trips/1/itinerary/generate'), async ({ request }) => {
        sent = await request.json()
        return HttpResponse.json({
          ...emptyPlan,
          days: [
            {
              dayNumber: 1,
              date: '2027-01-10',
              stops: [stop],
              knownCost: '0.00',
              unknownCosts: 4,
            },
          ],
          totals: { known: '0.00', knownPerPerson: '0.00', budget: null, unknownCosts: 4 },
        })
      }),
    )

    fireEvent.click(await screen.findByRole('button', { name: 'Generate itinerary' }))

    expect(await screen.findByText('Test viewpoint')).toBeInTheDocument()
    expect(screen.getByText('Morning')).toBeInTheDocument()
    expect(screen.getByText(/entry fee unknown/i)).toBeInTheDocument()
    expect(screen.getByText(/the real total will be higher/i)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Regenerate day 1' })).toBeInTheDocument()
    expect(sent).toMatchObject({ pace: 'BALANCED', foodRate: null })
  })

  const links = (name: string) =>
    within(screen.getByRole('navigation', { name }))
      .getAllByRole('link')
      .map((link) => [link.textContent, link.getAttribute('href')])

  it('offers the working screens in the sidebar and the phone bar', () => {
    renderAt('/', guest, statusWith('OFF'), catalogue)

    expect(links('Main')).toEqual([
      ['Explore', '/'],
      ['Destinations', '/destinations'],
      ['Map', '/map'],
      ['Itinerary', '/plan'],
      ['My Trips', '/trips'],
      ['Budget Planner', '/budget'],
      ['Account', '/account'],
    ])
    expect(links('Bottom')).toEqual([
      ['Home', '/'],
      ['Discover', '/destinations'],
      ['Plan', '/plan'],
      ['Trips', '/trips'],
      ['Profile', '/account'],
    ])
  })

  it('marks only the current page in both menus', async () => {
    renderAt('/destinations', guest, statusWith('OFF'), catalogue)

    for (const [menu, name] of [
      ['Main', 'Destinations'],
      ['Bottom', 'Discover'],
    ] as const) {
      const current = within(screen.getByRole('navigation', { name: menu }))
        .getAllByRole('link')
        .filter((link) => link.getAttribute('aria-current') === 'page')
      expect(current).toEqual([screen.getByRole('link', { name })])
    }
  })

  it('lets keyboard users skip past the menu', () => {
    renderAt('/missing', guest, statusWith('OFF'))

    const skip = screen.getByRole('link', { name: 'Skip to content' })
    expect(document.querySelector('a, button, input')).toBe(skip)
    fireEvent.click(skip)
    expect(screen.getByRole('main')).toHaveFocus()
  })

  it('lets a signed-in phone user reach the budget and sign out from the profile', async () => {
    document.cookie = 'XSRF-TOKEN=token-1'
    renderAt(
      '/account',
      signedIn,
      statusWith('OFF'),
      catalogue,
      http.post(api('/auth/logout'), () => new HttpResponse(null, { status: 204 })),
    )

    expect(await screen.findByRole('link', { name: 'Budget planner' })).toHaveAttribute(
      'href',
      '/budget',
    )
    const main = screen.getByRole('main')
    fireEvent.click(within(main).getByRole('button', { name: 'Sign out' }))

    expect(await screen.findByRole('link', { name: 'Sign in' })).toBeInTheDocument()
  })

  const area = {
    id: 'a1',
    name: 'Goa',
    status: 'READY',
    fetchedOn: '2026-12-14',
    regions: [
      { id: 'n', name: 'North Goa', categories: { CAFE: 1 } },
      { id: 's', name: 'South Goa', categories: { BEACH: 1 } },
    ],
    attribution: '© OpenStreetMap contributors.',
  }
  const beach = {
    id: 'osm:way/1',
    name: 'Test beach',
    category: 'BEACH',
    region: 'South Goa',
    latitude: 15,
    longitude: 74,
    openingHours: null,
    listedFee: null,
    free: false,
    cuisine: null,
    website: null,
    sourceUrl: 'https://www.openstreetmap.org/way/1',
    retrievedOn: '2026-12-14',
  }

  it('links a destination to its explore page', async () => {
    renderAt(
      '/destinations/goa',
      guest,
      statusWith('OFF'),
      catalogue,
      http.get(api('/destinations/goa'), () => HttpResponse.json({ destination: goa, bases: [] })),
    )

    expect(await screen.findByRole('link', { name: 'Explore all of Goa' })).toHaveAttribute(
      'href',
      '/destinations/goa/explore',
    )
  })

  it('lists explored places with their source and filters them by region', async () => {
    document.cookie = 'XSRF-TOKEN=token-1'
    const asked: string[] = []
    renderAt(
      '/destinations/goa/explore',
      guest,
      statusWith('OFF'),
      http.post(api('/areas'), () => HttpResponse.json(area)),
      http.get(api('/areas/a1/places'), ({ request }) => {
        asked.push(new URL(request.url).search)
        return HttpResponse.json({ items: [beach], total: 1, more: false })
      }),
    )

    expect(await screen.findByRole('heading', { name: 'Test beach' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'OpenStreetMap' })).toHaveAttribute(
      'href',
      beach.sourceUrl,
    )
    expect(screen.getByRole('button', { name: 'Cafés (1)' })).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'South Goa' }))
    expect(screen.queryByRole('button', { name: 'Cafés (1)' })).not.toBeInTheDocument()
    await screen.findByRole('heading', { name: 'Test beach' })
    expect(asked.at(-1)).toContain('region=s')
  })

  it('says when the list could not be completed', async () => {
    document.cookie = 'XSRF-TOKEN=token-1'
    renderAt(
      '/destinations/goa/explore',
      guest,
      statusWith('OFF'),
      http.post(api('/areas'), () =>
        HttpResponse.json({ ...area, status: 'FAILED', fetchedOn: null, regions: [] }),
      ),
    )

    expect(await screen.findByRole('alert')).toHaveTextContent('not complete')
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument()
  })
})
