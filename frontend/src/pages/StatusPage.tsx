import { SystemStatusPanel } from '../components/SystemStatusPanel'

export function StatusPage() {
  return (
    <>
      <h1 className="font-display text-3xl">Service status</h1>
      <SystemStatusPanel />
    </>
  )
}
