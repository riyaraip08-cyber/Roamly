import { photoCredits } from '../utils/photoCredits'

/** A destination photo, or a plain colour where we have no licensed one. */
export function Cover({ slug, className = '' }: { slug: string; className?: string }) {
  if (!(slug in photoCredits)) {
    return <div className={`bg-linear-to-br from-emerald-800 to-teal-500 ${className}`} />
  }
  return <img src={`/destinations/${slug}.jpg`} alt="" className={`object-cover ${className}`} />
}

export function PhotoCredit({ slug }: { slug: string }) {
  const credit = photoCredits[slug]
  if (!credit) return null
  return (
    <p className="text-xs text-slate-500">
      Photo:{' '}
      <a href={credit.url} className="underline" target="_blank" rel="noreferrer">
        {credit.artist}
      </a>
      , {credit.licence}, resized.
    </p>
  )
}
