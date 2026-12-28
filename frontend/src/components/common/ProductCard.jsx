import { Link } from 'react-router-dom'
import { Star, ShoppingCart, Heart, Eye } from 'lucide-react'
import { useSelector, useDispatch } from 'react-redux'
import { addToCartItem } from '../../store/slices/cartSlice'
import { wishlistService } from '../../services/api/wishlistService'
import { formatCurrency, calculateDiscount } from '../../utils/formatters'
import { toast } from 'react-toastify'

const ProductCard = ({ product }) => {
  const { isAuthenticated } = useSelector(state => state.auth)
  const dispatch = useDispatch()

  const handleAddToCart = async (e) => {
    e.preventDefault()
    e.stopPropagation()
    if (!isAuthenticated) {
      toast.info('Please login to add items to cart')
      return
    }
    try {
      await dispatch(addToCartItem({ productId: product.id, quantity: 1 })).unwrap()
      toast.success('Added to cart!')
    } catch (err) {
      toast.error(typeof err === 'string' ? err : err?.apiMessage || err?.message || 'Failed to add to cart')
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
      <div className="card card-hover-lift overflow-hidden">
        {/* Image */}
        <div className="relative aspect-square overflow-hidden bg-secondary-100 dark:bg-secondary-800">
          <img
            src={product.primaryImage || product.images?.[0] || 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=400&h=400&fit=crop'}
            alt={product.name}
            className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
          />
          
          {/* Discount Badge */}
          {discount > 0 && (
            <div className="absolute top-2 left-2 bg-error text-white text-xs font-bold px-2 py-1 rounded dark:bg-error">
              {discount}% OFF
            </div>
          )}

          {/* Quick Actions */}
          <div className="absolute top-2 right-2 flex flex-col space-y-2 opacity-0 group-hover:opacity-100 transition-all duration-300 translate-x-2 group-hover:translate-x-0">
            <button
              onClick={handleAddToCart}
              className="p-2 bg-surface rounded-full shadow-md hover:bg-primary-600 hover:text-white transition-colors dark:bg-surface dark:hover:bg-primary-500"
              title="Add to Cart"
            >
              <ShoppingCart className="h-4 w-4" />
            </button>
            <button
              onClick={handleAddToWishlist}
              className="p-2 bg-surface rounded-full shadow-md hover:bg-red-500 hover:text-white transition-colors dark:bg-surface"
              title="Add to Wishlist"
            >
              <Heart className="h-4 w-4" />
            </button>
            <button
              onClick={handleQuickView}
              className="p-2 bg-surface rounded-full shadow-md hover:bg-primary-600 hover:text-white transition-colors dark:bg-surface dark:hover:bg-primary-500"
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
          <h3 className="font-medium text-text-primary mb-2 line-clamp-2 group-hover:text-primary-600 dark:group-hover:text-primary-400 transition-colors">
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
                      ? 'text-yellow-400 dark:text-yellow-300 fill-current'
                      : 'text-secondary-300 dark:text-secondary-600'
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

          {/* Low stock urgency */}
          {product.stockQuantity > 0 && product.stockQuantity <= 5 && (
            <span className="inline-block mt-1 text-xs font-semibold text-warning dark:text-warning bg-warning/10 dark:bg-warning/20 px-2 py-0.5 rounded-full">
              Only {product.stockQuantity} left
            </span>
          )}

          {/* Stock Status */}
          <div className="text-sm">
            {product.stockQuantity > 0 ? (
              <span className="text-accent-600 dark:text-accent-400 font-medium">
                In Stock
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
