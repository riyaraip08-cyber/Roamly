import { SystemStatusPanel } from '../components/SystemStatusPanel'

export function StatusPage() {
  return (
    <>
      <h1 className="text-3xl font-bold">Service status</h1>
      <SystemStatusPanel />
    </>
  )
}
