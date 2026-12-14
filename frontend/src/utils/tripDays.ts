const DAY = 86_400_000

/** Today's date where the viewer is, as yyyy-mm-dd. */
export function today(now = new Date()): string {
  const pad = (value: number) => String(value).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

/** Days until a trip starts, or left in one under way, counting today. */
export function tripDays(
  startDate: string | null,
  endDate: string | null,
  current = today(),
): { label: string; value: string } {
  if (!startDate || !endDate) return { label: 'Days to go', value: 'No dates' }
  const between = (from: string, to: string) =>
    Math.round((Date.parse(to) - Date.parse(from)) / DAY)
  if (current < startDate)
    return { label: 'Days to go', value: String(between(current, startDate)) }
  if (current <= endDate)
    return { label: 'Days left', value: String(between(current, endDate) + 1) }
  return { label: 'Days left', value: 'Trip over' }
}
