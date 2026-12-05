const Table = ({ headers, children, className = '' }) => {
  return (
    <div className={`card overflow-hidden ${className}`}>
      <div className="overflow-x-auto">
        <table className="w-full">
          <thead className="bg-secondary-50">
            <tr>
              {headers.map((header, index) => (
                <th
                  key={index}
                  className={`px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider ${
                    header.align === 'right' ? 'text-right' : ''
                  }`}
                >
                  {header.label}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="bg-surface divide-y divide-secondary-200">
            {children}
          </tbody>
        </table>
      </div>
    </div>
  )
}

export default Table
