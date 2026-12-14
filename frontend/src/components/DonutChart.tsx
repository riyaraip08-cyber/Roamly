import { useState } from 'react'

export interface Slice {
  key: string
  label: string
  value: number
  display: string
  colour: string
}

const GAP = 0.7

/** Shares of a whole. The legend carries every label and value, so colour is never the only cue. */
export function DonutChart({
  slices,
  centre,
  caption,
}: {
  slices: Slice[]
  centre: string
  caption: string
}) {
  const [active, setActive] = useState<string | null>(null)
  const total = slices.reduce((sum, slice) => sum + slice.value, 0)
  const share = (slice: Slice) => (slice.value / total) * 100
  const offsets = slices.map((_, index) =>
    slices.slice(0, index).reduce((sum, slice) => sum + share(slice), 0),
  )
  const focused = slices.find((slice) => slice.key === active)

  return (
    <div className="flex flex-col items-center gap-5 sm:flex-row">
      <svg
        viewBox="0 0 200 200"
        className="size-52 shrink-0"
        role="img"
        aria-label="Spending by category"
      >
        <g transform="rotate(-90 100 100)" fill="none">
          {slices.map((slice, index) => {
            const length = Math.max(share(slice) - (slices.length > 1 ? GAP : 0), 0.1)
            return (
              <circle
                key={slice.key}
                cx="100"
                cy="100"
                r="76"
                pathLength="100"
                stroke={slice.colour}
                strokeWidth={active === slice.key ? 32 : 26}
                strokeDasharray={`${length} ${100 - length}`}
                strokeDashoffset={-offsets[index]!}
                onMouseEnter={() => setActive(slice.key)}
                onMouseLeave={() => setActive(null)}
              >
                <title>{`${slice.label}: ${slice.display}`}</title>
              </circle>
            )
          })}
        </g>
        <text x="100" y="100" textAnchor="middle" className="fill-white text-2xl font-semibold">
          {focused ? `${Math.round(share(focused))}%` : centre}
        </text>
        <text x="100" y="120" textAnchor="middle" className="fill-slate-400 text-xs">
          {focused ? focused.label : caption}
        </text>
      </svg>
      <ul className="w-full space-y-2 text-sm">
        {slices.map((slice) => (
          <li
            key={slice.key}
            className={`flex items-center gap-2 rounded-md px-2 py-1 ${active === slice.key ? 'bg-white/10' : ''}`}
            onMouseEnter={() => setActive(slice.key)}
            onMouseLeave={() => setActive(null)}
          >
            <svg viewBox="0 0 10 10" className="size-2.5 shrink-0" aria-hidden="true">
              <circle cx="5" cy="5" r="5" fill={slice.colour} />
            </svg>
            <span className="flex-1 text-slate-300">{slice.label}</span>
            <span className="text-slate-400">{Math.round(share(slice))}%</span>
            <span className="w-24 text-right font-medium text-white">{slice.display}</span>
          </li>
        ))}
      </ul>
    </div>
  )
}
