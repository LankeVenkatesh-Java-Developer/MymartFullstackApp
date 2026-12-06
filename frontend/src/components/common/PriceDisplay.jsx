import { formatCurrency, calculateDiscount } from '../../utils/formatters'

const PriceDisplay = ({ price, originalPrice, size = 'md', showDiscount = true, className = '' }) => {
  const sizes = {
    sm: 'text-sm',
    md: 'text-lg',
    lg: 'text-2xl',
    xl: 'text-3xl',
  }

  const discount = originalPrice ? calculateDiscount(originalPrice, price) : 0

  return (
    <div className={className}>
      <div className="flex items-baseline space-x-2">
        <span className={`font-bold text-text-primary ${sizes[size]}`}>
          {formatCurrency(price)}
        </span>
        {originalPrice && originalPrice > price && (
          <span className={`text-text-secondary line-through ${sizes[size] === 'xl' ? 'text-lg' : sizes[size] === 'lg' ? 'text-base' : 'text-sm'}`}>
            {formatCurrency(originalPrice)}
          </span>
        )}
      </div>
      {showDiscount && discount > 0 && (
        <span className="text-accent-600 dark:text-accent-400 text-sm font-medium">
          {discount}% off
        </span>
      )}
    </div>
  )
}

export default PriceDisplay
