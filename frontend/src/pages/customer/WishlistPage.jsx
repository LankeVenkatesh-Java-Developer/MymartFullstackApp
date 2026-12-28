import { useState, useEffect, useCallback } from 'react'
import { Link } from 'react-router-dom'
import { wishlistService } from '../../services/api/wishlistService'
import { mapProduct, unwrap } from '../../utils/apiMappers'
import ProductCard from '../../components/common/ProductCard'
import { Heart, Loader2, Trash2 } from 'lucide-react'
import { toast } from 'react-toastify'

const WishlistPage = () => {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [removingId, setRemovingId] = useState(null)

  const loadWishlist = useCallback(async () => {
    setLoading(true)
    try {
      const res = await wishlistService.getWishlist()
      const list = unwrap(res) || []
      setItems(list.map(w => ({
        wishlistId: w.id,
        product: mapProduct(w.product),
      })).filter(w => w.product))
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to load wishlist')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { void Promise.resolve().then(loadWishlist) }, [loadWishlist])

  const handleRemove = async (productId) => {
    setRemovingId(productId)
    try {
      await wishlistService.removeFromWishlist(productId)
      setItems(prev => prev.filter(w => w.product.id !== productId))
      toast.success('Removed from wishlist')
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to remove item')
    } finally {
      setRemovingId(null)
    }
  }

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div className="flex items-center mb-6">
        <Heart className="h-7 w-7 text-red-500 mr-3" />
        <div>
          <h1 className="text-3xl font-bold text-text-primary">My Wishlist</h1>
          <p className="text-text-secondary mt-1">{items.length} item{items.length !== 1 ? 's' : ''} saved</p>
        </div>
      </div>

      {loading ? (
        <div className="flex justify-center py-20">
          <Loader2 className="animate-spin h-10 w-10 text-primary-600" />
        </div>
      ) : items.length === 0 ? (
        <div className="text-center py-20">
          <Heart className="h-16 w-16 text-secondary-300 mx-auto mb-4" />
          <h2 className="text-xl font-semibold text-text-primary mb-2">Your wishlist is empty</h2>
          <p className="text-text-secondary mb-6">Save products you love for later</p>
          <Link to="/products" className="btn-primary">Browse Products</Link>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
          {items.map(({ wishlistId, product }) => (
            <div key={wishlistId} className="relative group">
              <ProductCard product={product} />
              <button
                onClick={() => handleRemove(product.id)}
                disabled={removingId === product.id}
                className="absolute top-2 right-2 p-2 bg-surface rounded-full shadow-md text-error hover:bg-error hover:text-white transition-colors disabled:opacity-50"
                title="Remove from wishlist"
              >
                {removingId === product.id
                  ? <Loader2 className="h-4 w-4 animate-spin" />
                  : <Trash2 className="h-4 w-4" />}
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

export default WishlistPage
