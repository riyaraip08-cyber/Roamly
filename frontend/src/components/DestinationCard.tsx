import { Link } from 'react-router'
import type { Destination } from '../types/domain'
import { Cover } from './Cover'

export function TagList({ tags }: { tags: string[] }) {
  return (
    <ul className="flex flex-wrap gap-1.5">
      {tags.map((tag) => (
        <li key={tag} className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs text-slate-600">
          {tag}
        </li>
      ))}
    </ul>
  )
}

export function DestinationCard({
  destination,
  selected = false,
}: {
  destination: Destination
  selected?: boolean
}) {
  return (
    <Link
      to={`/destinations/${destination.slug}`}
      aria-current={selected ? 'page' : undefined}
      className={`group flex flex-col overflow-hidden rounded-2xl border bg-white shadow-xs transition hover:-translate-y-0.5 hover:shadow-lg focus-visible:ring-2 focus-visible:ring-teal-600 focus-visible:outline-none ${selected ? 'border-teal-600 ring-2 ring-teal-600/40' : 'border-slate-200'}`}
    >
      <Cover slug={destination.slug} className="h-40 w-full" />
      <div className="flex flex-1 flex-col gap-2 p-4">
        <h3 className="text-lg font-semibold">{destination.name}</h3>
        <p className="text-sm text-slate-500">{destination.state}</p>
        <TagList tags={destination.tags} />
      </div>
    </Link>
  )
}
