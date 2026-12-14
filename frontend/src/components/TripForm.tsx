import { useState, type FormEvent } from 'react'
import type { Destination, Trip, TripInput } from '../types/domain'
import { ErrorNotice } from './Feedback'

const interestOptions = [
  'nature',
  'mountains',
  'waterfalls',
  'beaches',
  'heritage',
  'spiritual',
  'wildlife',
  'trekking',
  'adventure',
  'food',
]

interface Props {
  destinations: Destination[]
  trip?: Trip
  initialDestination?: string
  submitLabel: string
  pending: boolean
  error: unknown
  onSubmit: (input: TripInput) => void
}

export function TripForm(props: Props) {
  const { trip } = props
  const [startDate, setStartDate] = useState(trip?.startDate ?? '')

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const text = (name: string) => String(form.get(name) ?? '').trim()
    const budget = text('budgetAmount')
    props.onSubmit({
      title: text('title'),
      origin: text('origin'),
      destinationSlug: text('destinationSlug'),
      startDate: text('startDate') || null,
      endDate: text('endDate') || null,
      travelerCount: Number(text('travelerCount')),
      budgetAmount: budget || null,
      budgetScope: budget ? (text('budgetScope') as TripInput['budgetScope']) : null,
      interests: form.getAll('interests').map(String),
      notes: text('notes'),
      version: trip?.version,
    })
  }

  return (
    <form onSubmit={handleSubmit} className="card grid gap-4 sm:grid-cols-2">
      <label className="block text-sm font-medium sm:col-span-2">
        Trip name
        <input name="title" className="field" required maxLength={100} defaultValue={trip?.title} />
      </label>
      <label className="block text-sm font-medium">
        Starting from
        <input
          name="origin"
          className="field"
          required
          maxLength={100}
          defaultValue={trip?.origin}
        />
      </label>
      <label className="block text-sm font-medium">
        Destination
        <select
          name="destinationSlug"
          className="field"
          required
          defaultValue={trip?.destinationSlug ?? props.initialDestination ?? ''}
        >
          <option value="" disabled>
            Choose…
          </option>
          {props.destinations.map((destination) => (
            <option key={destination.slug} value={destination.slug}>
              {destination.name}, {destination.state}
            </option>
          ))}
        </select>
      </label>
      <label className="block text-sm font-medium">
        Start date (optional)
        <input
          name="startDate"
          type="date"
          className="field"
          value={startDate}
          onChange={(event) => setStartDate(event.target.value)}
        />
      </label>
      <label className="block text-sm font-medium">
        End date
        <input
          name="endDate"
          type="date"
          className="field"
          min={startDate || undefined}
          required={startDate !== ''}
          defaultValue={trip?.endDate ?? ''}
        />
      </label>
      <label className="block text-sm font-medium">
        Travellers
        <input
          name="travelerCount"
          type="number"
          className="field"
          required
          min={1}
          max={20}
          defaultValue={trip?.travelerCount ?? 2}
        />
      </label>
      <div className="grid grid-cols-2 gap-2">
        <label className="block text-sm font-medium">
          Budget in ₹ (optional)
          <input
            name="budgetAmount"
            type="number"
            className="field"
            min={1}
            step="0.01"
            defaultValue={trip?.budgetAmount ?? ''}
          />
        </label>
        <label className="block text-sm font-medium">
          Budget is
          <select
            name="budgetScope"
            className="field"
            defaultValue={trip?.budgetScope ?? 'PER_PERSON'}
          >
            <option value="PER_PERSON">per person</option>
            <option value="TOTAL">for everyone</option>
          </select>
        </label>
      </div>
      <fieldset className="sm:col-span-2">
        <legend className="text-sm font-medium">What do you enjoy?</legend>
        <div className="mt-2 flex flex-wrap gap-x-4 gap-y-2">
          {interestOptions.map((interest) => (
            <label key={interest} className="flex items-center gap-1.5 text-sm">
              <input
                type="checkbox"
                name="interests"
                value={interest}
                defaultChecked={trip?.interests.includes(interest)}
                className="size-4 accent-teal-700"
              />
              {interest}
            </label>
          ))}
        </div>
      </fieldset>
      <label className="block text-sm font-medium sm:col-span-2">
        Anything else? (optional)
        <textarea
          name="notes"
          className="field"
          rows={3}
          maxLength={1000}
          placeholder="For example: we do not drive, and we prefer quiet places."
          defaultValue={trip?.notes ?? ''}
        />
      </label>
      {props.error != null && (
        <div className="sm:col-span-2">
          <ErrorNotice error={props.error} />
        </div>
      )}
      <div className="sm:col-span-2">
        <button type="submit" className="btn-primary" disabled={props.pending}>
          {props.submitLabel}
        </button>
      </div>
    </form>
  )
}
