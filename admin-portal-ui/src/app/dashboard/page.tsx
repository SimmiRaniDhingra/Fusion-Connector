import { PageHeading } from '@/components/ui/PageHeading'
import { StatCard } from '@/components/ui/StatCard'

export default function DashboardPage() {
  return (
    <div>
      <PageHeading title="Dashboard" subtitle="Overview of your Fusion IMS tenant" />
      <div className="grid grid-cols-1 gap-6 sm:grid-cols-3 mb-8">
        <StatCard label="Orgs" value="—" accent="orange" />
        <StatCard label="Active Connectors" value="—" accent="purple" />
        <StatCard label="Recent Audit Events" value="—" accent="eclipse" />
      </div>
      <p className="text-sm text-gray-500 font-open-sans">
        Connect your API key in{' '}
        <code className="font-mono bg-foxit-light-orange text-foxit-orange px-1.5 py-0.5 rounded text-xs">
          .env.local
        </code>{' '}
        to load live data.
      </p>
    </div>
  )
}
