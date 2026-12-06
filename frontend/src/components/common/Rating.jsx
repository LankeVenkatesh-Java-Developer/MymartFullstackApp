import { Star } from 'lucide-react'

const Rating = ({ value, max = 5, size = 'md', showValue = false, className = '' }) => {
  const sizes = {
    sm: 'h-3 w-3',
    md: 'h-4 w-4',
    lg: 'h-5 w-5',
  }

  return (
    <div className={`flex items-center ${className}`}>
      <div className="flex">
        {[...Array(max)].map((_, index) => (
          <Star
            key={index}
            className={`${sizes[size]} ${
              index < Math.floor(value)
                ? 'text-yellow-400 dark:text-yellow-300 fill-yellow-400'
                : index < value
                ? 'text-yellow-400 dark:text-yellow-300 fill-yellow-400/50'
                : 'text-secondary-300 dark:text-secondary-600'
            }`}
          />
        ))}
      </div>
      {showValue && (
        <span className="ml-2 text-sm text-text-secondary">{value.toFixed(1)}</span>
      )}
    </div>
  )
}

export default Rating
