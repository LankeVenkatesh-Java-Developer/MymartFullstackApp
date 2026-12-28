import { useState, useEffect, useCallback } from 'react'
import { useParams, Link, useNavigate } from 'react-router-dom'
import { useSelector, useDispatch } from 'react-redux'
import {
  Star, ShoppingCart, Heart, Share2, Truck, Shield, RotateCcw,
  Minus, Plus, Loader2, ChevronRight
} from 'lucide-react'
import { productService } from '../../services/api/productService'
import { addToCartItem } from '../../store/slices/cartSlice'
import { wishlistService } from '../../services/api/wishlistService'
import { reviewService } from '../../services/api/reviewService'
import { mapProduct, mapPage, unwrap } from '../../utils/apiMappers'
import { formatCurrency } from '../../utils/formatters'
import { toast } from 'react-toastify'

const ProductDetailsPage = () => {
  const { id } = useParams()
  const navigate = useNavigate()
  const { isAuthenticated } = useSelector(state => state.auth)
  const dispatch = useDispatch()

  const [product, setProduct] = useState(null)
  const [relatedProducts, setRelatedProducts] = useState([])
  const [reviews, setReviews] = useState([])
  const [reviewsTotal, setReviewsTotal] = useState(0)
  const [myReview, setMyReview] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [selectedImage, setSelectedImage] = useState(0)
  const [quantity, setQuantity] = useState(1)
  const [activeTab, setActiveTab] = useState('description')
  const [wishlisted, setWishlisted] = useState(false)
  const [addingToCart, setAddingToCart] = useState(false)

  const [reviewForm, setReviewForm] = useState({ rating: 5, title: '', comment: '' })
  const [submittingReview, setSubmittingReview] = useState(false)

  const loadProduct = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const res = await productService.getProductById(id)
      const p = mapProduct(unwrap(res))
      setProduct(p)
      const primaryIndex = p?.images?.indexOf(p?.primaryImage) ?? -1
      setSelectedImage(primaryIndex >= 0 ? primaryIndex : 0)

      // Related products from same category
      if (p?.categoryId) {
        productService.getProducts({ categoryId: p.categoryId, limit: 5 })
          .then(r => {
            const page = mapPage(unwrap(r), mapProduct)
            setRelatedProducts(page.items.filter(x => x.id !== p.id).slice(0, 4))
          })
          .catch(() => setRelatedProducts([]))
      }

      // Reviews
      reviewService.getProductReviews(id, { page: 1, limit: 10 })
        .then(r => {
          const page = mapPage(unwrap(r), x => x)
          setReviews(page.items)
          setReviewsTotal(page.total)
        })
        .catch(() => { setReviews([]); setReviewsTotal(0) })

      if (isAuthenticated) {
        reviewService.getMyReview(id)
          .then(r => setMyReview(unwrap(r)?.review || null))
          .catch(() => setMyReview(null))
        wishlistService.getWishlistIds()
          .then(r => {
            const ids = unwrap(r)?.productIds || []
            setWishlisted(ids.includes(Number(id)))
          })
          .catch(() => setWishlisted(false))
      }
    } catch (err) {
      setError(err.apiMessage || err.message || 'Failed to load product')
    } finally {
      setLoading(false)
    }
  }, [id, isAuthenticated])

  useEffect(() => {
    void Promise.resolve().then(loadProduct)
  }, [loadProduct])

  const handleQuantityChange = (newQuantity) => {
    if (newQuantity >= 1 && newQuantity <= (product?.stockQuantity || 1)) {
      setQuantity(newQuantity)
    }
  }

  const handleAddToCart = async () => {
    if (!isAuthenticated) {
      toast.info('Please login to add items to cart')
      navigate('/auth/login')
      return
    }
    setAddingToCart(true)
    try {
      await dispatch(addToCartItem({ productId: product.id, quantity })).unwrap()
      toast.success('Added to cart')
    } catch (err) {
      toast.error(typeof err === 'string' ? err : err?.apiMessage || err?.message || 'Failed to add to cart')
    } finally {
      setAddingToCart(false)
    }
  }

  const handleBuyNow = async () => {
    await handleAddToCart()
    navigate('/cart')
  }

  const handleWishlist = async () => {
    if (!isAuthenticated) {
      toast.info('Please login to use wishlist')
      navigate('/auth/login')
      return
    }
    try {
      const res = await wishlistService.toggleWishlist(product.id)
      const nowWishlisted = unwrap(res)?.wishlisted ?? !wishlisted
      setWishlisted(nowWishlisted)
      toast.success(nowWishlisted ? 'Added to wishlist' : 'Removed from wishlist')
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to update wishlist')
    }
  }

  const handleShare = () => {
    navigator.clipboard?.writeText(window.location.href)
    toast.success('Link copied to clipboard')
  }

  const handleSubmitReview = async (e) => {
    e.preventDefault()
    if (!isAuthenticated) {
      toast.info('Please login to write a review')
      navigate('/auth/login')
      return
    }
    setSubmittingReview(true)
    try {
      await reviewService.createReview(product.id, reviewForm)
      toast.success('Review submitted')
      setReviewForm({ rating: 5, title: '', comment: '' })
      loadProduct()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to submit review')
    } finally {
      setSubmittingReview(false)
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center py-24">
        <Loader2 className="h-10 w-10 animate-spin text-primary-600 dark:text-primary-400" />
      </div>
    )
  }

  if (error || !product) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-16 text-center">
        <p className="text-error text-lg mb-4">{error || 'Product not found'}</p>
        <Link to="/products" className="btn-primary">Back to Products</Link>
      </div>
    )
  }

  const discount = product.originalPrice > product.price
    ? Math.round(((product.originalPrice - product.price) / product.originalPrice) * 100)
    : 0

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      {/* Breadcrumb */}
      <nav className="flex items-center space-x-2 text-sm text-text-secondary mb-6">
        <Link to="/" className="hover:text-primary-600 dark:hover:text-primary-400">Home</Link>
        <ChevronRight className="h-4 w-4" />
        <Link to="/products" className="hover:text-primary-600 dark:hover:text-primary-400">Products</Link>
        <ChevronRight className="h-4 w-4" />
        <span className="text-text-primary">{product.name}</span>
      </nav>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8 mb-12">
        {/* Image Gallery */}
        <div>
          <div className="aspect-square bg-secondary-100 dark:bg-secondary-800 rounded-lg overflow-hidden mb-4">
            {product.images?.[selectedImage] ? (
              <img
                src={product.images[selectedImage]}
                alt={product.name}
                className="w-full h-full object-cover"
              />
            ) : (
              <div className="w-full h-full flex items-center justify-center text-text-secondary">
                No image available
              </div>
            )}
          </div>
          {product.images?.length > 1 && (
            <div className="flex space-x-2 overflow-x-auto">
              {product.images.map((image, index) => (
                <button
                  key={index}
                  onClick={() => setSelectedImage(index)}
                  className={`w-20 h-20 flex-shrink-0 rounded-lg overflow-hidden border-2 ${
                    selectedImage === index ? 'border-primary-600 dark:border-primary-500' : 'border-secondary-200 dark:border-secondary-700'
                  }`}
                >
                  <img src={image} alt={`${product.name} ${index + 1}`} className="w-full h-full object-cover" />
                </button>
              ))}
            </div>
          )}
        </div>

        {/* Product Info */}
        <div>
          <div className="mb-2">
            <span className="text-sm text-text-secondary uppercase tracking-wide">
              {product.brand} • {product.category}
            </span>
          </div>

          <h1 className="text-3xl font-bold text-text-primary mb-4">{product.name}</h1>

          <div className="flex items-center mb-4">
            <div className="flex items-center">
              {[...Array(5)].map((_, i) => (
                <Star
                  key={i}
                  className={`h-5 w-5 ${
                    i < Math.floor(product.rating)
                      ? 'text-yellow-400 dark:text-yellow-300 fill-current'
                      : 'text-secondary-300 dark:text-secondary-600'
                  }`}
                />
              ))}
            </div>
            <span className="ml-2 text-text-secondary">
              {product.rating} ({product.reviewCount} reviews)
            </span>
          </div>

          <div className="mb-6">
            <div className="flex items-center space-x-3">
              <span className="text-3xl font-bold text-text-primary">
                {formatCurrency(product.price)}
              </span>
              {product.originalPrice > product.price && (
                <>
                  <span className="text-xl text-text-secondary line-through">
                    {formatCurrency(product.originalPrice)}
                  </span>
                  <span className="bg-error text-white text-sm font-bold px-2 py-1 rounded dark:bg-error">
                    {discount}% OFF
                  </span>
                </>
              )}
            </div>
          </div>

          <div className="mb-6">
            {product.stockQuantity > 0 ? (
              <span className="text-accent-600 dark:text-accent-400 font-medium">
                ✓ In Stock ({product.stockQuantity} available)
              </span>
            ) : (
              <span className="text-error font-medium">
                ✗ Out of Stock
              </span>
            )}
          </div>

          <div className="mb-6">
            <label className="block text-sm font-medium text-text-primary mb-2">
              Quantity
            </label>
            <div className="flex items-center space-x-3">
              <button
                onClick={() => handleQuantityChange(quantity - 1)}
                className="p-2 border border-secondary-300 rounded-lg hover:bg-secondary-50 dark:border-secondary-600 dark:hover:bg-secondary-800"
                disabled={quantity <= 1}
              >
                <Minus className="h-4 w-4" />
              </button>
              <span className="px-4 py-2 border border-secondary-300 rounded-lg min-w-[60px] text-center dark:border-secondary-600 dark:bg-secondary-800">
                {quantity}
              </span>
              <button
                onClick={() => handleQuantityChange(quantity + 1)}
                className="p-2 border border-secondary-300 rounded-lg hover:bg-secondary-50 dark:border-secondary-600 dark:hover:bg-secondary-800"
                disabled={quantity >= product.stockQuantity}
              >
                <Plus className="h-4 w-4" />
              </button>
            </div>
          </div>

          <div className="flex flex-col sm:flex-row gap-4 mb-6">
            <button
              onClick={handleAddToCart}
              disabled={product.stockQuantity === 0 || addingToCart}
              className="flex-1 btn-primary flex items-center justify-center space-x-2 disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {addingToCart ? <Loader2 className="h-5 w-5 animate-spin" /> : <ShoppingCart className="h-5 w-5" />}
              <span>Add to Cart</span>
            </button>
            <button
              onClick={handleBuyNow}
              disabled={product.stockQuantity === 0 || addingToCart}
              className="flex-1 btn-accent flex items-center justify-center space-x-2 disabled:opacity-50 disabled:cursor-not-allowed"
            >
              <span>Buy Now</span>
            </button>
          </div>

          <div className="flex items-center space-x-4 mb-6">
            <button
              onClick={handleWishlist}
              className={`flex items-center space-x-2 ${wishlisted ? 'text-red-500' : 'text-text-secondary hover:text-primary-600 dark:hover:text-primary-400'}`}
            >
              <Heart className={`h-5 w-5 ${wishlisted ? 'fill-current' : ''}`} />
              <span>{wishlisted ? 'In Wishlist' : 'Add to Wishlist'}</span>
            </button>
            <button
              onClick={handleShare}
              className="flex items-center space-x-2 text-text-secondary hover:text-primary-600 dark:hover:text-primary-400"
            >
              <Share2 className="h-5 w-5" />
              <span>Share</span>
            </button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-6 border-t border-secondary-200 dark:border-secondary-700">
            <div className="flex items-center space-x-2">
              <Truck className="h-5 w-5 text-primary-600 dark:text-primary-400" />
              <span className="text-sm text-text-secondary">Free Shipping</span>
            </div>
            <div className="flex items-center space-x-2">
              <Shield className="h-5 w-5 text-accent-600 dark:text-accent-400" />
              <span className="text-sm text-text-secondary">Secure Payment</span>
            </div>
            <div className="flex items-center space-x-2">
              <RotateCcw className="h-5 w-5 text-primary-600 dark:text-primary-400" />
              <span className="text-sm text-text-secondary">Easy Returns</span>
            </div>
          </div>
        </div>
      </div>

      {/* Tabs */}
      <div className="mb-8">
        <div className="border-b border-secondary-200 dark:border-secondary-700">
          <nav className="flex space-x-8">
            {[
              { key: 'description', label: 'Description' },
              { key: 'specifications', label: 'Specifications' },
              { key: 'reviews', label: `Reviews (${reviewsTotal || product.reviewCount})` },
            ].map(tab => (
              <button
                key={tab.key}
                onClick={() => setActiveTab(tab.key)}
                className={`py-4 px-1 border-b-2 font-medium text-sm ${
                  activeTab === tab.key
                    ? 'border-primary-600 text-primary-600 dark:border-primary-500 dark:text-primary-400'
                    : 'border-transparent text-text-secondary hover:text-text-primary'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </nav>
        </div>

        <div className="py-6">
          {activeTab === 'description' && (
            <div className="prose max-w-none">
              <p className="text-text-secondary leading-relaxed">{product.description}</p>
            </div>
          )}

          {activeTab === 'specifications' && (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {product.taxPercent > 0 && (
                <div className="flex justify-between py-2 border-b border-secondary-100 dark:border-secondary-700">
                  <span className="text-text-secondary">Tax / GST</span>
                  <span className="font-medium text-text-primary">{product.taxPercent}%</span>
                </div>
              )}
              {product.weight > 0 && (
                <div className="flex justify-between py-2 border-b border-secondary-100 dark:border-secondary-700">
                  <span className="text-text-secondary">Weight</span>
                  <span className="font-medium text-text-primary">{product.weight}</span>
                </div>
              )}
              {product.dimensions && (
                <div className="flex justify-between py-2 border-b border-secondary-100 dark:border-secondary-700">
                  <span className="text-text-secondary">Dimensions</span>
                  <span className="font-medium text-text-primary">{product.dimensions}</span>
                </div>
              )}
              {Object.entries(product.specifications || {}).map(([key, value]) => (
                <div key={key} className="flex justify-between py-2 border-b border-secondary-100 dark:border-secondary-700">
                  <span className="text-text-secondary">{key}</span>
                  <span className="font-medium text-text-primary">{value}</span>
                </div>
              ))}
              {Object.keys(product.specifications || {}).length === 0 && (
                <p className="text-text-secondary">No specifications available.</p>
              )}
            </div>
          )}

          {activeTab === 'reviews' && (
            <div>
              {isAuthenticated && (
                <form onSubmit={handleSubmitReview} className="card p-6 mb-8">
                  <h3 className="font-semibold text-text-primary mb-4">
                    {myReview ? 'Edit Your Review' : 'Write a Review'}
                  </h3>
                  <div className="mb-4">
                    <label className="block text-sm font-medium text-text-primary mb-2">Rating</label>
                    <div className="flex space-x-1">
                      {[1, 2, 3, 4, 5].map(r => (
                        <button
                          key={r}
                          type="button"
                          onClick={() => setReviewForm(f => ({ ...f, rating: r }))}
                        >
                          <Star className={`h-6 w-6 ${r <= reviewForm.rating ? 'text-yellow-400 dark:text-yellow-300 fill-current' : 'text-secondary-300 dark:text-secondary-600'}`} />
                        </button>
                      ))}
                    </div>
                  </div>
                  <div className="mb-4">
                    <input
                      type="text"
                      placeholder="Review title (optional)"
                      value={reviewForm.title}
                      onChange={e => setReviewForm(f => ({ ...f, title: e.target.value }))}
                      className="w-full px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                    />
                  </div>
                  <div className="mb-4">
                    <textarea
                      placeholder="Share your experience..."
                      rows={4}
                      value={reviewForm.comment}
                      onChange={e => setReviewForm(f => ({ ...f, comment: e.target.value }))}
                      className="w-full px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                    />
                  </div>
                  <button type="submit" disabled={submittingReview} className="btn-primary">
                    {submittingReview ? 'Submitting...' : (myReview ? 'Update Review' : 'Submit Review')}
                  </button>
                </form>
              )}

              {reviews.length === 0 ? (
                <p className="text-text-secondary text-center py-8">No reviews yet. Be the first to review!</p>
              ) : (
                <div className="space-y-6">
                  {reviews.map(review => (
                    <div key={review.id} className="border-b border-secondary-100 dark:border-secondary-700 pb-6">
                      <div className="flex items-center justify-between mb-2">
                        <div className="flex items-center space-x-3">
                          <div className="flex">
                            {[...Array(5)].map((_, i) => (
                              <Star key={i} className={`h-4 w-4 ${i < review.rating ? 'text-yellow-400 dark:text-yellow-300 fill-current' : 'text-secondary-300 dark:text-secondary-600'}`} />
                            ))}
                          </div>
                          <span className="font-medium text-text-primary">{review.userName}</span>
                        </div>
                        <span className="text-sm text-text-secondary">
                          {review.createdAt ? new Date(review.createdAt).toLocaleDateString() : ''}
                        </span>
                      </div>
                      {review.title && <h4 className="font-medium text-text-primary mb-1">{review.title}</h4>}
                      <p className="text-text-secondary">{review.comment}</p>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      {/* Related Products */}
      {relatedProducts.length > 0 && (
        <div>
          <h2 className="text-2xl font-bold text-text-primary mb-6">Related Products</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
            {relatedProducts.map((relatedProduct) => (
              <Link
                key={relatedProduct.id}
                to={`/products/${relatedProduct.id}`}
                className="card overflow-hidden hover:shadow-lg transition-shadow"
              >
                <div className="aspect-square bg-secondary-100 dark:bg-secondary-800">
                  {relatedProduct.primaryImage || relatedProduct.images?.[0] ? (
                    <img
                      src={relatedProduct.primaryImage || relatedProduct.images[0]}
                      alt={relatedProduct.name}
                      className="w-full h-full object-cover"
                    />
                  ) : (
                    <div className="w-full h-full flex items-center justify-center text-text-secondary text-sm">
                      No image
                    </div>
                  )}
                </div>
                <div className="p-4">
                  <h3 className="font-medium text-text-primary mb-2 line-clamp-2">
                    {relatedProduct.name}
                  </h3>
                  <p className="text-lg font-bold text-text-primary">
                    {formatCurrency(relatedProduct.price)}
                  </p>
                </div>
              </Link>
            ))}
          </div>
        </div>
      )}
    </div>
  )
}

export default ProductDetailsPage
