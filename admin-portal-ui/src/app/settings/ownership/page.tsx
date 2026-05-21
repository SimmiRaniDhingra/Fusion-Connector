import { PageHeading } from '@/components/ui/PageHeading'

export default function OwnershipTransferPage() {
  return (
    <div>
      <PageHeading title="Ownership Transfer" />
      <p className="text-sm text-gray-600 mb-8 max-w-prose">
        Transfer tenant ownership to a Tenant Admin. This action requires secondary confirmation.
      </p>
      <div className="flex gap-4">
        <button
          type="button"
          disabled
          className="px-4 py-2 bg-gray-100 text-gray-400 rounded-md text-sm font-medium cursor-not-allowed"
        >
          Nominate New Owner
        </button>
        <button
          type="button"
          disabled
          className="px-4 py-2 bg-gray-100 text-gray-400 rounded-md text-sm font-medium cursor-not-allowed"
        >
          Confirm Transfer
        </button>
      </div>
    </div>
  )
}
