import { Link } from 'react-router'
import { Cover } from '../components/Cover'
import { DestinationCard } from '../components/DestinationCard'
import { ErrorNotice, Loading } from '../components/Feedback'
import { useAccount } from '../hooks/useAccount'
import { useDestinations } from '../hooks/useDestinations'

const featured = ['meghalaya', 'alleppey', 'hampi']

const steps = [
  { title: 'Explore', text: 'Browse destinations, with the source of every description shown.' },
  {
    title: 'Save your trip',
    text: 'Record dates, travellers and budget, then log what you spend.',
  },
  {
    title: 'Plan the days',
    text: 'Generate an itinerary by day, then change any stop. It follows rules, not AI.',
  },
]

export function LandingPage() {
  const { data: account } = useAccount()
  const destinations = useDestinations()

  return (
    <div className="space-y-14">
      <section className="relative isolate overflow-hidden rounded-[1.25rem] px-6 py-20 text-white sm:px-12">
        <Cover slug="meghalaya" className="absolute inset-0 -z-20 size-full" />
        <div className="absolute inset-0 -z-10 bg-linear-to-r from-slate-950/85 to-slate-900/30" />
        <h1 className="font-display max-w-2xl text-3xl sm:text-5xl">Find your somewhere.</h1>
        <p className="mt-4 max-w-xl text-lg text-white/90">
          Explore destinations across India, generate a day-by-day itinerary and keep track of what
          you spend.
        </p>
        <div className="mt-8 flex flex-wrap gap-3">
          <Link
            to={account ? '/trips/new' : '/register'}
            className="btn bg-white text-[#183D32] hover:bg-[#D9E3D8]"
          >
            {account ? 'Plan a new trip' : 'Start planning'}
          </Link>
          <Link to="/destinations" className="btn border border-white/60 text-white">
            Browse destinations
          </Link>
        </div>
      </section>

      <section>
        <h2 className="font-display text-2xl">How it works</h2>
        <ol className="mt-4 grid gap-4 sm:grid-cols-3">
          {steps.map((step, index) => (
            <li key={step.title} className="card">
              <span className="text-sm font-bold text-accent">Step {index + 1}</span>
              <h3 className="mt-1 font-semibold">{step.title}</h3>
              <p className="mt-1 text-sm text-subtle">{step.text}</p>
            </li>
          ))}
        </ol>
      </section>

      <section>
        <div className="flex items-baseline justify-between gap-4">
          <h2 className="font-display text-2xl">Places to start</h2>
          <Link to="/destinations" className="text-sm font-medium text-accent underline">
            See all
          </Link>
        </div>
        {destinations.isPending && <Loading />}
        {destinations.isError && <ErrorNotice error={destinations.error} />}
        <div className="mt-4 grid gap-4 sm:grid-cols-3">
          {destinations.data
            ?.filter((destination) => featured.includes(destination.slug))
            .map((destination) => (
              <DestinationCard key={destination.slug} destination={destination} />
            ))}
        </div>
      </section>
    </div>
  )
}
