import { PageHeading } from '@/components/ui/PageHeading'
import { PlaceholderTable } from '@/components/ui/PlaceholderTable'

interface OrgAdminsPageProps {
  params: Promise<{ orgId: string }>
}

export default async function OrgAdminsPage({ params }: OrgAdminsPageProps) {
  const { orgId } = await params

  return (
    <div>
      <PageHeading title="Org Admins" />
      <p className="text-sm text-gray-500 mb-6">
        Org ID: <span className="font-mono text-gray-900">{orgId}</span>
      </p>
      <PlaceholderTable columns={['Email', 'Role', 'State', 'Actions']} />
    </div>
  )
}
