import { Link } from 'react-router-dom'
import { useState } from 'react'

const FALLBACK_IMAGE = 'https://images.unsplash.com/photo-1441986300917-64674bd600d8?w=400&h=400&fit=crop'

const CategoryCard = ({ category }) => {
  const [imgError, setImgError] = useState(false)
  const imageSrc = category.image && !imgError ? category.image : FALLBACK_IMAGE

  return (
    <Link
      to={`/products?category=${category.id}`}
      className="group block"
    >
      <div className="card overflow-hidden hover:shadow-lg transition-all duration-300 hover:-translate-y-1">
        <div className="aspect-square overflow-hidden bg-secondary-100 dark:bg-secondary-800 relative">
          <img
            src={imageSrc}
            alt={category.name}
            className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
            onError={() => setImgError(true)}
            loading="lazy"
          />
        </div>
        <div className="p-3 text-center">
          <h3 className="font-medium text-text-primary group-hover:text-primary-600 dark:group-hover:text-primary-400 transition-colors line-clamp-2 text-sm md:text-base">
            {category.name}
          </h3>
          <p className="text-xs text-text-secondary mt-1">
            {category.productCount || 0} products
          </p>
        </div>
      </div>
    </Link>
  )
}

export default CategoryCard
