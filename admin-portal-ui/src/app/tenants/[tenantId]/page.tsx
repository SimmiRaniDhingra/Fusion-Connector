import { PageHeading } from '@/components/ui/PageHeading'

interface TenantPageProps {
  params: Promise<{ tenantId: string }>
}

export default async function TenantDetailPage({ params }: TenantPageProps) {
  const { tenantId } = await params

  return (
    <div>
      <PageHeading title="Tenant Details" />
      <div className="bg-white rounded-lg border border-gray-200 p-6 max-w-2xl space-y-4">
        <div>
          <span className="text-sm font-medium text-gray-500">Tenant ID</span>
          <p className="mt-1 text-sm text-gray-900 font-mono">{tenantId}</p>
        </div>
        <div>
          <span className="text-sm font-medium text-gray-500">Name</span>
          <p className="mt-1 text-sm text-gray-400 italic">—</p>
        </div>
        <div>
          <span className="text-sm font-medium text-gray-500">Contact Email</span>
          <p className="mt-1 text-sm text-gray-400 italic">—</p>
        </div>
        <div>
          <span className="text-sm font-medium text-gray-500">Webhook URL</span>
          <p className="mt-1 text-sm text-gray-400 italic">—</p>
        </div>
        <div className="pt-4 border-t border-gray-100">
          <button
            type="button"
            disabled
            className="px-4 py-2 bg-gray-100 text-gray-400 rounded-md text-sm font-medium cursor-not-allowed"
          >
            Rotate API Key
          </button>
        </div>
      </div>
    </div>
  )
}
