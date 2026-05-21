import { PageHeading } from '@/components/ui/PageHeading'
import { PlaceholderTable } from '@/components/ui/PlaceholderTable'

export default function TenantAdminsPage() {
  return (
    <div>
      <PageHeading title="Tenant Admins" />
      <PlaceholderTable columns={['Email', 'Role', 'State', 'Actions']} />
    </div>
  )
}
