const ProgressBar = ({ value, max = 100, className = '', showLabel = false }) => {
  const percentage = Math.min((value / max) * 100, 100)

  return (
    <div className={className}>
      {showLabel && (
        <div className="flex justify-between text-sm mb-1">
          <span className="text-text-secondary">{value}</span>
          <span className="text-text-secondary">{max}</span>
        </div>
      )}
      <div className="w-full bg-secondary-200 rounded-full h-2">
        <div
          className="bg-primary-700 h-2 rounded-full transition-all duration-300"
          style={{ width: `${percentage}%` }}
        />
      </div>
    </div>
  )
}

export default ProgressBar
