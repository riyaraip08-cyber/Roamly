import { Link } from 'react-router'

export function NotFoundPage() {
  return (
    <>
      <h1 className="font-display text-2xl">Page not found</h1>
      <Link to="/" className="mt-4 inline-block underline">
        Go to the home page
      </Link>
    </>
  )
}
