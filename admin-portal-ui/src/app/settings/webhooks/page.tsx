import { PageHeading } from '@/components/ui/PageHeading'

export default function WebhookSettingsPage() {
  return (
    <div>
      <PageHeading title="Webhook Settings" />
      <div className="bg-white rounded-lg border border-gray-200 p-6 max-w-lg space-y-4 mb-6">
        <div>
          <span className="block text-sm font-medium text-gray-500 mb-1">Webhook URL</span>
          <p className="text-sm text-gray-400 italic">—</p>
        </div>
        <div>
          <span className="block text-sm font-medium text-gray-500 mb-1">Webhook Secret</span>
          <p className="text-sm text-gray-400 font-mono tracking-widest">••••••••</p>
        </div>
      </div>
      <button
        type="button"
        disabled
        className="px-4 py-2 bg-gray-100 text-gray-400 rounded-md text-sm font-medium cursor-not-allowed"
      >
        Update Webhook
      </button>
    </div>
  )
}
