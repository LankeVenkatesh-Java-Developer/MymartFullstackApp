import { Link } from 'react-router-dom'

const CategoryCard = ({ category }) => {
  return (
    <Link
      to={`/products?category=${category.id}`}
      className="group block"
    >
      <div className="card overflow-hidden hover:shadow-lg transition-shadow duration-300">
        <div className="aspect-square overflow-hidden bg-secondary-100">
          <img
            src={category.image}
            alt={category.name}
            className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
          />
        </div>
        <div className="p-3 text-center">
          <h3 className="font-medium text-text-primary group-hover:text-primary-700 transition-colors">
            {category.name}
          </h3>
          <p className="text-xs text-text-secondary mt-1">
            {category.productCount} products
          </p>
        </div>
      </div>
    </Link>
  )
}

export default CategoryCard
