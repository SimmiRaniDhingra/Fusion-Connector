export function StatCard({
  label,
  value,
  accent,
}: {
  label: string
  value: string
  accent?: 'orange' | 'purple' | 'eclipse'
}) {
  const borderAccent =
    accent === 'orange'
      ? 'border-l-4 border-l-foxit-orange'
      : accent === 'purple'
      ? 'border-l-4 border-l-foxit-shadowberry'
      : accent === 'eclipse'
      ? 'border-l-4 border-l-foxit-eclipse'
      : ''

  return (
    <div className={`bg-white rounded-lg border border-gray-200 p-6 ${borderAccent}`}>
      <p className="text-sm text-gray-500 font-open-sans">{label}</p>
      <p className="text-3xl font-bold text-foxit-eclipse font-barlow mt-1">{value}</p>
    </div>
  )
}
