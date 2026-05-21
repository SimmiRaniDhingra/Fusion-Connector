export function PlaceholderTable({ columns }: { columns: string[] }) {
  return (
    <div className="overflow-x-auto rounded-lg border border-gray-200">
      <table className="min-w-full divide-y divide-gray-200">
        <thead className="bg-foxit-eclipse">
          <tr>
            {columns.map((col) => (
              <th
                key={col}
                className="px-4 py-3 text-left text-xs font-semibold text-gray-300 uppercase tracking-wider font-open-sans"
              >
                {col}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="bg-white divide-y divide-gray-100">
          <tr>
            <td
              colSpan={columns.length}
              className="px-4 py-8 text-center text-sm text-gray-400 font-open-sans"
            >
              No data yet
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  )
}
