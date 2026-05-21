import { PageHeading } from '@/components/ui/PageHeading'
import { PlaceholderTable } from '@/components/ui/PlaceholderTable'

export default function AuditPage() {
  return (
    <div>
      <PageHeading title="Audit Log" />
      <PlaceholderTable columns={['Time', 'Actor', 'Action', 'Target', 'Org']} />
    </div>
  )
}
