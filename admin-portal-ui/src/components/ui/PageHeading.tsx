export function PageHeading({ title, subtitle }: { title: string; subtitle?: string }) {
  return (
    <div className="mb-6">
      <h1 className="text-2xl font-bold text-foxit-eclipse font-barlow">{title}</h1>
      {subtitle && <p className="mt-1 text-sm text-gray-500 font-open-sans">{subtitle}</p>}
    </div>
  )
}
