import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { getJson } from '../services/apiClient'
import { destinationDetailSchema, type Destination } from '../types/domain'
import { formatDate } from '../utils/format'
import { Cover, PhotoCredit } from './Cover'
import { TagList } from './DestinationCard'
import { ErrorNotice, Loading } from './Feedback'

function Description({ destination }: { destination: Destination }) {
  const { summary, source } = destination
  if (!summary || !source) {
    return <p className="text-sm text-slate-500">No sourced description yet.</p>
  }
  return (
    <>
      <p className="text-sm leading-relaxed text-slate-700">{summary}</p>
      <p className="mt-2 text-xs text-slate-500">
        From{' '}
        <a href={source.url} className="underline" target="_blank" rel="noreferrer">
          {source.name}
        </a>
        , {source.licence}. Retrieved {formatDate(source.retrievedOn)}. Confidence:{' '}
        {source.confidence.toLowerCase()} (community written).
      </p>
    </>
  )
}

export function DestinationPanel({ slug }: { slug: string }) {
  const query = useQuery({
    queryKey: ['destinations', slug],
    queryFn: () =>
      getJson(`/api/v1/destinations/${encodeURIComponent(slug)}`, destinationDetailSchema),
  })

  if (query.isPending) return <Loading />
  if (query.isError) return <ErrorNotice error={query.error} />
  const { destination, bases } = query.data

  return (
    <article className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
      <Cover slug={destination.slug} className="h-56 w-full" />
      <div className="space-y-4 p-5">
        <div>
          <h2 className="text-2xl font-bold">{destination.name}</h2>
          <p className="text-slate-500">{destination.state}</p>
        </div>
        <TagList tags={destination.tags} />
        <Description destination={destination} />
        {bases.length > 0 && (
          <section className="space-y-3">
            <h3 className="font-semibold">Where to base yourself</h3>
            {bases.map((base) => (
              <div key={base.slug} className="rounded-xl bg-slate-50 p-3">
                <h4 className="mb-1 font-medium">{base.name}</h4>
                <Description destination={base} />
              </div>
            ))}
          </section>
        )}
        <p className="text-xs text-slate-500">
          Check opening times, permits, road and weather conditions with official sources before you
          travel.
        </p>
        <Link to={`/trips/new?destination=${destination.slug}`} className="btn-primary w-full">
          Plan a trip here
        </Link>
        <PhotoCredit slug={destination.slug} />
      </div>
    </article>
  )
}
