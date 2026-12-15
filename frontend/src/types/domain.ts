import { z } from 'zod'

export const profileSchema = z.object({
  email: z.string(),
  displayName: z.string(),
  role: z.enum(['TRAVELER', 'ADMIN']),
  createdAt: z.string(),
})

const destinationSchema = z.object({
  slug: z.string(),
  name: z.string(),
  state: z.string(),
  explorable: z.boolean(),
  tags: z.array(z.string()),
  latitude: z.number().nullable(),
  longitude: z.number().nullable(),
  summary: z.string().nullable(),
  source: z
    .object({
      name: z.string(),
      url: z.url({ protocol: /^https$/ }),
      licence: z.string(),
      retrievedOn: z.string(),
      confidence: z.enum(['HIGH', 'MEDIUM', 'LOW']),
    })
    .nullable(),
})

export const destinationListSchema = z.array(destinationSchema)

export const destinationDetailSchema = z.object({
  destination: destinationSchema,
  bases: z.array(destinationSchema),
})

export const tripSchema = z.object({
  id: z.string(),
  title: z.string(),
  origin: z.string(),
  destinationSlug: z.string(),
  startDate: z.string().nullable(),
  endDate: z.string().nullable(),
  nights: z.number().nullable(),
  travelerCount: z.number(),
  budgetAmount: z.string().nullable(),
  budgetScope: z.enum(['PER_PERSON', 'TOTAL']).nullable(),
  budgetTotal: z.string().nullable(),
  budgetPerPerson: z.string().nullable(),
  currency: z.string(),
  interests: z.array(z.string()),
  notes: z.string().nullable(),
  version: z.number(),
})

export const tripListSchema = z.array(tripSchema)

export const categories = ['TRAVEL', 'STAY', 'FOOD', 'ACTIVITIES', 'OTHER'] as const
export type Category = (typeof categories)[number]

export const activityListSchema = z.array(
  z.object({
    id: z.string(),
    dayNumber: z.number(),
    startTime: z.string().nullable(),
    category: z.enum(categories),
    title: z.string(),
    note: z.string().nullable(),
  }),
)

export const budgetSchema = z.object({
  currency: z.string(),
  budget: z.string().nullable(),
  spent: z.string(),
  remaining: z.string().nullable(),
  categories: z.array(z.object({ category: z.enum(categories), amount: z.string() })),
  expenses: z.array(
    z.object({
      id: z.string(),
      category: z.enum(categories),
      label: z.string(),
      amount: z.string(),
      spentOn: z.string(),
    }),
  ),
})

export type Profile = z.infer<typeof profileSchema>
export type Destination = z.infer<typeof destinationSchema>
export type Trip = z.infer<typeof tripSchema>
export type Budget = z.infer<typeof budgetSchema>
export type Activity = z.infer<typeof activityListSchema>[number]

export interface TripInput {
  title: string
  origin: string
  destinationSlug: string
  startDate: string | null
  endDate: string | null
  travelerCount: number
  budgetAmount: string | null
  budgetScope: 'PER_PERSON' | 'TOTAL' | null
  interests: string[]
  notes: string
  version?: number
}
