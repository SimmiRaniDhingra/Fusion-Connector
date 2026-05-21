import { PageHeading } from '@/components/ui/PageHeading'
import { PlaceholderTable } from '@/components/ui/PlaceholderTable'

interface AuditOrgPageProps {
  params: Promise<{ orgId: string }>
}

export default async function AuditOrgPage({ params }: AuditOrgPageProps) {
  const { orgId } = await params

  return (
    <div>
      <PageHeading title="Audit Log — Org" />
      <p className="text-sm text-gray-500 mb-6">
        Org ID: <span className="font-mono text-gray-900">{orgId}</span>
      </p>
      <PlaceholderTable columns={['Time', 'Actor', 'Action', 'Target', 'Org']} />
    </div>
  )
}
