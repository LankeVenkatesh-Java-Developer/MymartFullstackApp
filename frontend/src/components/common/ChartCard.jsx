const ChartCard = ({ title, subtitle, children, className = '' }) => {
  return (
    <div className={`card p-6 ${className}`}>
      <div className="mb-4">
        <h3 className="text-lg font-semibold text-text-primary">{title}</h3>
        {subtitle && (
          <p className="text-sm text-text-secondary mt-1">{subtitle}</p>
        )}
      </div>
      {children}
    </div>
  )
}

export default ChartCard
