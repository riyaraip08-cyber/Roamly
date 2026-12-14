import { PhotoCredit } from '../components/Cover'
import { photoCredits } from '../utils/photoCredits'

export function CreditsPage() {
  return (
    <>
      <h1 className="text-3xl font-bold">Credits</h1>
      <p className="mt-2 text-slate-600">
        Descriptions come from Wikivoyage (CC BY-SA 4.0) and are linked where they appear. Photos
        come from Wikimedia Commons. Places used in itineraries are © OpenStreetMap contributors,
        under the Open Database Licence.
      </p>
      <ul className="mt-6 space-y-2">
        {Object.keys(photoCredits).map((slug) => (
          <li key={slug} className="flex flex-wrap gap-x-3">
            <span className="w-28 text-sm font-medium capitalize">{slug}</span>
            <PhotoCredit slug={slug} />
          </li>
        ))}
      </ul>
    </>
  )
}
