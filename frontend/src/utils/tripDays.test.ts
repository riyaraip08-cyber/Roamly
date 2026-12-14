import { describe, expect, it } from 'vitest'
import { tripDays } from './tripDays'

describe('tripDays', () => {
  it('counts down before a trip and counts today during it', () => {
    expect(tripDays('2027-01-10', '2027-01-15', '2027-01-08')).toEqual({
      label: 'Days to go',
      value: '2',
    })
    expect(tripDays('2027-01-10', '2027-01-15', '2027-01-15').value).toBe('1')
    expect(tripDays('2027-01-10', '2027-01-15', '2027-01-16').value).toBe('Trip over')
    expect(tripDays(null, null).value).toBe('No dates')
  })
})
