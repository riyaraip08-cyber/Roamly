import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { DonutChart } from '../components/DonutChart'
import { ErrorNotice, Loading } from '../components/Feedback'
import { getJson, send } from '../services/apiClient'
import { budgetSchema, categories, tripListSchema, type Budget, type Trip } from '../types/domain'
import { formatDate, formatMoney } from '../utils/format'
import { categoryStyle } from '../utils/category'
import { today, tripDays } from '../utils/tripDays'

const panel = 'rounded-2xl border border-white/10 bg-[#0f2238] p-4'
const input =
  'mt-1 block w-full rounded-lg border border-white/15 bg-[#0b1a2e] px-3 py-2 text-sm text-white scheme-dark focus:ring-2 focus:ring-teal-500 focus:outline-none'

const rowButton =
  'cursor-pointer rounded px-2 py-1 text-xs text-slate-400 hover:bg-white/10 hover:text-white'

export function BudgetPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const trips = useQuery({
    queryKey: ['trips'],
    queryFn: () => getJson('/api/v1/trips', tripListSchema),
  })

  if (trips.isPending) return <Loading />
  if (trips.isError) return <ErrorNotice error={trips.error} />
  const trip = id ? trips.data.find((candidate) => candidate.id === id) : trips.data[0]

  return (
    <div className="-m-4 min-h-full space-y-4 bg-[#0b1a2e] p-4 text-white sm:-m-6 sm:p-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <h1 className="text-2xl font-bold">Trip budget & expenses</h1>
        {trips.data.length > 0 && (
          <label className="text-xs text-slate-400">
            Trip
            <select
              className={input}
              value={trip?.id ?? ''}
              onChange={(event) => void navigate(`/budget/${event.target.value}`)}
            >
              {trips.data.map((option) => (
                <option key={option.id} value={option.id}>
                  {option.title}
                </option>
              ))}
            </select>
          </label>
        )}
      </div>
      {trip ? (
        <TripBudget key={trip.id} trip={trip} />
      ) : (
        <p className={panel}>
          {id ? 'Trip not found.' : 'Save a trip first, then track what you spend on it.'}{' '}
          <Link to="/trips/new" className="underline">
            New trip
          </Link>
        </p>
      )}
    </div>
  )
}

function TripBudget({ trip }: { trip: Trip }) {
  const queryClient = useQueryClient()
  const path = `/api/v1/trips/${trip.id}`
  // Under the trips key, so it is dropped with them on sign-out.
  const key = ['trips', trip.id, 'budget']
  const budget = useQuery({ queryKey: key, queryFn: () => getJson(`${path}/budget`, budgetSchema) })
  const store = (data: Budget) => queryClient.setQueryData(key, data)

  const add = useMutation({
    mutationFn: async (form: HTMLFormElement) =>
      budgetSchema.parse(
        await send('POST', `${path}/expenses`, Object.fromEntries(new FormData(form))),
      ),
    onSuccess: (data, form) => {
      form.reset()
      store(data)
    },
  })
  const [editingId, setEditingId] = useState<string | null>(null)
  const update = useMutation({
    mutationFn: async ({ id, form }: { id: string; form: HTMLFormElement }) =>
      budgetSchema.parse(
        await send('PUT', `${path}/expenses/${id}`, Object.fromEntries(new FormData(form))),
      ),
    onSuccess: (data) => {
      setEditingId(null)
      store(data)
    },
  })
  const remove = useMutation({
    mutationFn: async (expenseId: string) =>
      budgetSchema.parse(await send('DELETE', `${path}/expenses/${expenseId}`)),
    onSuccess: store,
  })

  if (budget.isPending) return <Loading />
  if (budget.isError) return <ErrorNotice error={budget.error} />
  const data = budget.data
  const money = (amount: string) => formatMoney(amount, data.currency)
  const days = tripDays(trip.startDate, trip.endDate)
  const over = data.remaining !== null && Number(data.remaining) < 0
  const tiles = [
    { label: 'Budget', value: data.budget ? money(data.budget) : 'Not set' },
    { label: 'Spent', value: money(data.spent) },
    {
      label: over ? '⚠ Over budget by' : 'Remaining',
      value: data.remaining ? money(data.remaining.replace('-', '')) : 'Not set',
    },
    days,
  ]
  const used = data.budget
    ? `${Math.round((Number(data.spent) / Number(data.budget)) * 100)}%`
    : money(data.spent)

  function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    add.mutate(event.currentTarget)
  }

  return (
    <>
      <dl className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {tiles.map((tile) => (
          <div key={tile.label} className={panel}>
            <dt className="text-sm text-slate-400">{tile.label}</dt>
            <dd className="mt-1 text-2xl font-semibold">{tile.value}</dd>
          </div>
        ))}
      </dl>

      <div className="grid gap-3 xl:grid-cols-[1.4fr_1fr]">
        <section className={panel}>
          <h2 className="mb-4 font-semibold">Spending categories</h2>
          {data.categories.length === 0 ? (
            <p className="text-sm text-slate-400">Nothing spent yet. Add your first expense.</p>
          ) : (
            <DonutChart
              centre={used}
              caption={data.budget ? 'of budget used' : 'spent'}
              slices={data.categories.map(({ category, amount }) => ({
                key: category,
                label: categoryStyle[category].label,
                value: Number(amount),
                display: money(amount),
                colour: categoryStyle[category].colour,
              }))}
            />
          )}
        </section>

        <section className={panel}>
          <h2 className="font-semibold">Add expense</h2>
          <form onSubmit={onSubmit} className="mt-2 grid grid-cols-2 gap-2 text-xs text-slate-400">
            <ExpenseFields />
            {add.isError && (
              <div className="col-span-2">
                <ErrorNotice error={add.error} />
              </div>
            )}
            <button type="submit" className="btn-primary col-span-2" disabled={add.isPending}>
              + Add expense
            </button>
          </form>
        </section>
      </div>

      <section className={panel}>
        <h2 className="font-semibold">Recent expenses</h2>
        {remove.isError && <ErrorNotice error={remove.error} />}
        {data.expenses.length === 0 && (
          <p className="mt-2 text-sm text-slate-400">No expenses recorded.</p>
        )}
        <ul className="divide-y divide-white/10">
          {data.expenses.map((expense) =>
            expense.id === editingId ? (
              <li key={expense.id} className="py-2.5">
                <form
                  aria-label={`Edit ${expense.label}`}
                  onSubmit={(event) => {
                    event.preventDefault()
                    update.mutate({ id: expense.id, form: event.currentTarget })
                  }}
                  className="grid grid-cols-2 gap-2 text-xs text-slate-400"
                >
                  <ExpenseFields expense={expense} />
                  {update.isError && (
                    <div className="col-span-2">
                      <ErrorNotice error={update.error} />
                    </div>
                  )}
                  <button type="submit" className="btn-primary" disabled={update.isPending}>
                    Save changes
                  </button>
                  <button type="button" className={rowButton} onClick={() => setEditingId(null)}>
                    Cancel
                  </button>
                </form>
              </li>
            ) : (
              <li key={expense.id} className="flex flex-wrap items-center gap-x-3 gap-y-1 py-2.5">
                <div className="w-full min-w-0 sm:w-auto sm:flex-1">
                  <p className="break-words">{expense.label}</p>
                  <p className="text-xs text-slate-400">
                    {categoryStyle[expense.category].label} · {formatDate(expense.spentOn)}
                  </p>
                </div>
                <span className="mr-auto font-medium sm:mr-0">{money(expense.amount)}</span>
                <button
                  type="button"
                  className={rowButton}
                  aria-label={`Edit ${expense.label}`}
                  onClick={() => {
                    update.reset()
                    setEditingId(expense.id)
                  }}
                >
                  Edit
                </button>
                <button
                  type="button"
                  className={rowButton}
                  aria-label={`Remove ${expense.label}`}
                  onClick={() => remove.mutate(expense.id)}
                  disabled={remove.isPending}
                >
                  Remove
                </button>
              </li>
            ),
          )}
        </ul>
      </section>
    </>
  )
}

function ExpenseFields({ expense }: { expense?: Budget['expenses'][number] }) {
  return (
    <>
      <label className="col-span-2">
        What was it?
        <input
          name="label"
          className={input}
          required
          maxLength={80}
          defaultValue={expense?.label}
        />
      </label>
      <label>
        Amount (₹)
        <input
          name="amount"
          type="number"
          className={input}
          required
          min="0.01"
          step="0.01"
          defaultValue={expense?.amount}
        />
      </label>
      <label>
        Category
        <select name="category" className={input} defaultValue={expense?.category}>
          {categories.map((category) => (
            <option key={category} value={category}>
              {categoryStyle[category].label}
            </option>
          ))}
        </select>
      </label>
      <label className="col-span-2">
        Date
        <input
          name="spentOn"
          type="date"
          className={input}
          required
          defaultValue={expense?.spentOn ?? today()}
        />
      </label>
    </>
  )
}
