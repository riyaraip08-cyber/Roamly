import type { Category } from '../types/domain'

// Fixed per category so a colour never changes meaning. Checked for colour-blind separation.
export const categoryStyle: Record<Category, { label: string; colour: string }> = {
  TRAVEL: { label: 'Travel', colour: '#338ced' },
  STAY: { label: 'Stay', colour: '#e76624' },
  FOOD: { label: 'Food', colour: '#00a888' },
  ACTIVITIES: { label: 'Activities', colour: '#d28e05' },
  OTHER: { label: 'Other', colour: '#e24d8b' },
}
