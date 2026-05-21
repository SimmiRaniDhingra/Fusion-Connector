import { PageHeading } from '@/components/ui/PageHeading'
import { PlaceholderTable } from '@/components/ui/PlaceholderTable'

interface OrgDetailPageProps {
  params: Promise<{ orgId: string }>
}

export default async function OrgDetailPage({ params }: OrgDetailPageProps) {
  const { orgId } = await params

  return (
    <div>
      <PageHeading title="Org Details" />
      <p className="text-sm text-gray-500 mb-6">
        Org ID: <span className="font-mono text-gray-900">{orgId}</span>
      </p>

      <section className="mb-8">
        <h2 className="text-lg font-semibold text-gray-800 mb-3">Connectors</h2>
        <PlaceholderTable columns={['Connector ID', 'Type', 'Status']} />
      </section>

      <section className="mb-8">
        <h2 className="text-lg font-semibold text-gray-800 mb-3">Field Maps</h2>
        <PlaceholderTable columns={['Field Map ID', 'Source', 'Target']} />
      </section>

      <section>
        <h2 className="text-lg font-semibold text-gray-800 mb-3">Org Admins</h2>
        <PlaceholderTable columns={['Email', 'Role', 'State', 'Actions']} />
      </section>
    </div>
  )
}
