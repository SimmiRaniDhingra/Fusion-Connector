import { PageHeading } from '@/components/ui/PageHeading'
import { PlaceholderTable } from '@/components/ui/PlaceholderTable'

export default function OrgsPage() {
  return (
    <div>
      <PageHeading title="Organisations" />
      <PlaceholderTable columns={['Org ID', 'Name', 'External ID', 'Status']} />
    </div>
  )
}
