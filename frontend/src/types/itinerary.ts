import { z } from 'zod'
import { categories } from './domain'

export const spotSchema = z.object({
  id: z.string(),
  name: z.string(),
  category: z.string(),
  latitude: z.number(),
  longitude: z.number(),
  openingHours: z.string().nullable(),
  listedFee: z.string().nullable(),
  cuisine: z.string().nullable(),
})

const stopSchema = z.object({
  id: z.string(),
  startTime: z.string().nullable(),
  category: z.enum(categories),
  title: z.string(),
  note: z.string().nullable(),
  durationMinutes: z.number().nullable(),
  generated: z.boolean(),
  place: spotSchema.nullable(),
  legKm: z.number().nullable(),
  legMinutes: z.number().nullable(),
  costPerPerson: z.string().nullable(),
})

export const settingsSchema = z.object({
  pace: z.enum(['RELAXED', 'BALANCED', 'PACKED']),
  transport: z.enum(['WALK', 'PUBLIC', 'TAXI', 'SELF_DRIVE']),
  stayType: z.enum(['HOSTEL', 'HOMESTAY', 'HOTEL', 'RESORT']),
  stayRate: z.number().nullable(),
  foodRate: z.number().nullable(),
  transportRate: z.number().nullable(),
})

export const itinerarySchema = z.object({
  settings: settingsSchema,
  days: z.array(
    z.object({
      dayNumber: z.number(),
      date: z.string().nullable(),
      stops: z.array(stopSchema),
      knownCost: z.string(),
      unknownCosts: z.number(),
    }),
  ),
  totals: z.object({
    known: z.string(),
    knownPerPerson: z.string(),
    budget: z.string().nullable(),
    unknownCosts: z.number(),
  }),
  warnings: z.array(z.string()),
  attribution: z.string(),
})

export type Itinerary = z.infer<typeof itinerarySchema>
export type Day = Itinerary['days'][number]
export type Stop = Day['stops'][number]
export type Settings = z.infer<typeof settingsSchema>
