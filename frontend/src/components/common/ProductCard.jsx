import { Link } from 'react-router-dom'
import { Star, ShoppingCart, Heart, Eye } from 'lucide-react'
import { useSelector } from 'react-redux'
import { cartService } from '../../services/api/cartService'
import { wishlistService } from '../../services/api/wishlistService'
import { formatCurrency, calculateDiscount } from '../../utils/formatters'
import { toast } from 'react-toastify'

const ProductCard = ({ product }) => {
  const { isAuthenticated } = useSelector(state => state.auth)

  const handleAddToCart = async (e) => {
    e.preventDefault()
    e.stopPropagation()
    if (!isAuthenticated) {
      toast.info('Please login to add items to cart')
      return
    }
    try {
      await cartService.addToCart(product.id, 1)
      toast.success('Added to cart!')
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to add to cart')
    }
  }

  const handleAddToWishlist = async (e) => {
    e.preventDefault()
    e.stopPropagation()
    if (!isAuthenticated) {
      toast.info('Please login to add items to wishlist')
      return
    }
    try {
      await wishlistService.addToWishlist(product.id)
      toast.success('Added to wishlist!')
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to add to wishlist')
    }
  }

  const handleQuickView = (e) => {
    e.preventDefault()
    e.stopPropagation()
    // Navigate to product details page
    window.location.href = `/products/${product.id}`
  }

  const discount = calculateDiscount(product.originalPrice, product.price)

  return (
    <Link to={`/products/${product.id}`} className="group">
      <div className="card overflow-hidden hover:shadow-lg transition-shadow duration-300">
        {/* Image */}
        <div className="relative aspect-square overflow-hidden bg-secondary-100">
          <img
            src={product.images[0]}
            alt={product.name}
            className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
          />
          
          {/* Discount Badge */}
          {discount > 0 && (
            <div className="absolute top-2 left-2 bg-error text-white text-xs font-bold px-2 py-1 rounded">
              {discount}% OFF
            </div>
          )}

          {/* Quick Actions */}
          <div className="absolute top-2 right-2 flex flex-col space-y-2 opacity-0 group-hover:opacity-100 transition-opacity duration-300">
            <button
              onClick={handleAddToCart}
              className="p-2 bg-surface rounded-full shadow-md hover:bg-primary-700 hover:text-white transition-colors"
              title="Add to Cart"
            >
              <ShoppingCart className="h-4 w-4" />
            </button>
            <button
              onClick={handleAddToWishlist}
              className="p-2 bg-surface rounded-full shadow-md hover:bg-red-500 hover:text-white transition-colors"
              title="Add to Wishlist"
            >
              <Heart className="h-4 w-4" />
            </button>
            <button
              onClick={handleQuickView}
              className="p-2 bg-surface rounded-full shadow-md hover:bg-primary-700 hover:text-white transition-colors"
              title="Quick View"
            >
              <Eye className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* Content */}
        <div className="p-4">
          {/* Brand */}
          <p className="text-xs text-text-secondary uppercase tracking-wide mb-1">
            {product.brand}
          </p>

          {/* Name */}
          <h3 className="font-medium text-text-primary mb-2 line-clamp-2 group-hover:text-primary-700 transition-colors">
            {product.name}
          </h3>

          {/* Rating */}
          <div className="flex items-center mb-2">
            <div className="flex items-center">
              {[...Array(5)].map((_, i) => (
                <Star
                  key={i}
                  className={`h-4 w-4 ${
                    i < Math.floor(product.rating)
                      ? 'text-yellow-400 fill-current'
                      : 'text-secondary-300'
                  }`}
                />
              ))}
            </div>
            <span className="ml-2 text-sm text-text-secondary">
              ({product.reviewCount})
            </span>
          </div>

          {/* Price */}
          <div className="flex items-center space-x-2 mb-3">
            <span className="text-lg font-bold text-text-primary">
              {formatCurrency(product.price)}
            </span>
            {product.originalPrice > product.price && (
              <span className="text-sm text-text-secondary line-through">
                {formatCurrency(product.originalPrice)}
              </span>
            )}
          </div>

          {/* Stock Status */}
          <div className="text-sm">
            {product.stockQuantity > 0 ? (
              <span className="text-accent-600 font-medium">
                In Stock ({product.stockQuantity})
              </span>
            ) : (
              <span className="text-error font-medium">Out of Stock</span>
            )}
          </div>
        </div>
      </div>
    </Link>
  )
}

export default ProductCard
