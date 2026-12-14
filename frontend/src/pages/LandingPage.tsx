import { SystemStatusPanel } from '../components/SystemStatusPanel'

const principles = [
  {
    title: 'Sourced, not guessed',
    text: 'Time-sensitive details will show where they came from and when they were checked.',
  },
  {
    title: 'Honest about gaps',
    text: 'When something cannot be verified, the plan will say so.',
  },
  {
    title: 'You stay in control',
    text: 'Changes made by chat will be shown for you to confirm first.',
  },
]

export function LandingPage() {
  return (
    <>
      <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">
        Plan a trip by describing it
      </h1>
      <p className="mt-4 max-w-2xl text-lg text-slate-600">
        Roamly is being built to turn a request like the one below into a day-by-day plan with a
        budget and a map.
      </p>
      <figure className="mt-6 rounded-lg border border-slate-200 bg-slate-50 p-4">
        <figcaption className="text-sm font-medium text-slate-500">Example request</figcaption>
        <blockquote className="mt-1">
          “6 days in Meghalaya from Bangalore for 4 people. We love waterfalls and quiet places, and
          we don’t drive.”
        </blockquote>
      </figure>
      <p className="mt-4 rounded border border-teal-200 bg-teal-50 p-3 text-teal-900">
        Trip planning is not available yet. This is an early build.
      </p>

      <ul className="mt-10 grid gap-4 sm:grid-cols-3">
        {principles.map((principle) => (
          <li key={principle.title} className="rounded-lg border border-slate-200 p-4">
            <h2 className="font-medium">{principle.title}</h2>
            <p className="mt-1 text-sm text-slate-600">{principle.text}</p>
          </li>
        ))}
      </ul>

      <SystemStatusPanel />
    </>
  )
}
