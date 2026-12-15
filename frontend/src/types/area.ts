import { z } from 'zod'

export const areaSchema = z.object({
  id: z.string(),
  name: z.string(),
  status: z.enum(['PENDING', 'FETCHING', 'READY', 'FAILED']),
  fetchedOn: z.string().nullable(),
  regions: z.array(
    z.object({
      id: z.string(),
      name: z.string(),
      categories: z.record(z.string(), z.number()),
    }),
  ),
  attribution: z.string(),
})

export const placePageSchema = z.object({
  items: z.array(
    z.object({
      id: z.string(),
      name: z.string(),
      category: z.string(),
      region: z.string(),
      latitude: z.number(),
      longitude: z.number(),
      openingHours: z.string().nullable(),
      listedFee: z.string().nullable(),
      free: z.boolean(),
      cuisine: z.string().nullable(),
      // Written by map contributors, so only web addresses are turned into links.
      website: z
        .string()
        .regex(/^https?:\/\//i)
        .nullable(),
      sourceUrl: z.string().startsWith('https://www.openstreetmap.org/'),
      retrievedOn: z.string(),
    }),
  ),
  total: z.number(),
  more: z.boolean(),
})

export type Area = z.infer<typeof areaSchema>
export type AreaPlace = z.infer<typeof placePageSchema>['items'][number]
