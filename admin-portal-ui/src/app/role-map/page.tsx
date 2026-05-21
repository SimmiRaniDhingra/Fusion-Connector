import { PageHeading } from '@/components/ui/PageHeading'

const exampleMappings: { source: string; target: string }[] = [
  { source: 'admin', target: 'ORG_ADMIN' },
  { source: 'user', target: 'ORG_USER' },
]

export default function RoleMapPage() {
  return (
    <div>
      <PageHeading title="Role Map" />
      <div className="bg-white rounded-lg border border-gray-200 p-6 max-w-lg mb-6">
        <dl className="divide-y divide-gray-100">
          {exampleMappings.map(({ source, target }) => (
            <div key={source} className="flex items-center py-3">
              <dt className="w-1/2 text-sm font-mono text-gray-700">{source}</dt>
              <dd className="w-1/2 text-sm font-mono text-indigo-600">{target}</dd>
            </div>
          ))}
        </dl>
      </div>
      <button
        type="button"
        disabled
        className="px-4 py-2 bg-gray-100 text-gray-400 rounded-md text-sm font-medium cursor-not-allowed"
      >
        Edit Role Map
      </button>
    </div>
  )
}
