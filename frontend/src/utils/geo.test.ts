import { describe, expect, it } from 'vitest'
import { straightLineKm } from './geo'

describe('straightLineKm', () => {
  it('measures one degree of latitude as about 111 km', () => {
    expect(
      straightLineKm({ latitude: 0, longitude: 0 }, { latitude: 1, longitude: 0 }),
    ).toBeCloseTo(111.2, 0)
  })
})
