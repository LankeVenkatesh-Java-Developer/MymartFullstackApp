import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useSelector, useDispatch } from 'react-redux'
import {
  fetchCart,
  updateCartItem,
  removeCartItem,
  clearCartItems,
  applyCoupon,
  removeCoupon,
} from '../../store/slices/cartSlice'
import { formatCurrency } from '../../utils/formatters'
import { Trash2, Plus, Minus, ShoppingBag, Loader2, Tag } from 'lucide-react'
import { toast } from 'react-toastify'

const CartPage = () => {
  const dispatch = useDispatch()
  const { cart, loading, error } = useSelector(state => state.cart)
  const [initialLoading, setInitialLoading] = useState(true)
  const [couponInput, setCouponInput] = useState('')
  const [applyingCoupon, setApplyingCoupon] = useState(false)

  useEffect(() => {
    dispatch(fetchCart()).finally(() => setInitialLoading(false))
  }, [dispatch])

  const handleQuantityChange = async (item, newQuantity) => {
    if (newQuantity < 1 || loading) return
    if (newQuantity > (item.product?.stockQuantity || 1)) {
      toast.error('Quantity exceeds available stock')
      return
    }
    try {
      await dispatch(updateCartItem({ itemId: item.id, quantity: newQuantity })).unwrap()
    } catch (err) {
      toast.error(typeof err === 'string' ? err : 'Failed to update quantity')
    }
  }

  const handleRemoveItem = async (itemId) => {
    try {
      await dispatch(removeCartItem(itemId)).unwrap()
      toast.success('Item removed from cart')
    } catch (err) {
      toast.error(typeof err === 'string' ? err : 'Failed to remove item')
    }
  }

  const handleClearCart = async () => {
    if (!window.confirm('Are you sure you want to clear your cart?')) return
    try {
      await dispatch(clearCartItems()).unwrap()
    } catch (err) {
      toast.error(typeof err === 'string' ? err : 'Failed to clear cart')
    }
  }

  const handleApplyCoupon = async (e) => {
    e.preventDefault()
    if (!couponInput.trim()) return
    setApplyingCoupon(true)
    try {
      await dispatch(applyCoupon(couponInput.trim())).unwrap()
      toast.success('Coupon applied')
      setCouponInput('')
    } catch (err) {
      toast.error(typeof err === 'string' ? err : 'Invalid coupon')
    } finally {
      setApplyingCoupon(false)
    }
  }

  const handleRemoveCoupon = async () => {
    try {
      await dispatch(removeCoupon()).unwrap()
    } catch (err) {
      toast.error(typeof err === 'string' ? err : 'Failed to remove coupon')
    }
  }

  if (initialLoading) {
    return (
      <div className="flex items-center justify-center py-24">
        <Loader2 className="h-10 w-10 animate-spin text-primary-600 dark:text-primary-400" />
      </div>
    )
  }

  if (error && cart.items.length === 0) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-16 text-center">
        <p className="text-error text-lg mb-4">{error}</p>
        <button onClick={() => dispatch(fetchCart())} className="btn-primary">Retry</button>
      </div>
    )
  }

  const items = cart.items

  if (items.length === 0) {
    return (
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
        <div className="text-center">
          <ShoppingBag className="h-24 w-24 text-secondary-300 dark:text-secondary-600 mx-auto mb-4" />
          <h1 className="text-2xl font-bold text-text-primary mb-2">Your cart is empty</h1>
          <p className="text-text-secondary mb-6">Looks like you haven't added anything to your cart yet.</p>
          <Link to="/products" className="btn-primary">
            Continue Shopping
          </Link>
        </div>
      </div>
    )
  }

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <h1 className="text-3xl font-bold text-text-primary mb-8">Shopping Cart</h1>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Cart Items */}
        <div className="lg:col-span-2">
          <div className="card overflow-hidden">
            {/* Header */}
            <div className="hidden md:grid grid-cols-12 gap-4 p-4 bg-secondary-50 dark:bg-secondary-800 border-b border-secondary-200 dark:border-secondary-700">
              <div className="col-span-6 font-medium text-text-primary">Product</div>
              <div className="col-span-2 font-medium text-text-primary text-center">Price</div>
              <div className="col-span-2 font-medium text-text-primary text-center">Quantity</div>
              <div className="col-span-2 font-medium text-text-primary text-right">Total</div>
            </div>

            {/* Items */}
            <div className="divide-y divide-secondary-200 dark:divide-secondary-700">
              {items.map((item) => (
                <div key={item.id} className="p-4">
                  <div className="grid grid-cols-1 md:grid-cols-12 gap-4 items-center">
                    {/* Product Info */}
                    <div className="md:col-span-6 flex items-center space-x-4">
                      <Link to={`/products/${item.product?.id || item.productId}`} className="flex-shrink-0">
                        <img
                          src={item.product?.images?.[0] || 'https://via.placeholder.com/80'}
                          alt={item.product?.name || 'Product'}
                          className="w-20 h-20 object-cover rounded-lg"
                        />
                      </Link>
                      <div className="flex-1 min-w-0">
                        <Link
                          to={`/products/${item.product?.id || item.productId}`}
                          className="font-medium text-text-primary hover:text-primary-600 dark:hover:text-primary-400 line-clamp-2"
                        >
                          {item.product?.name || 'Product'}
                        </Link>
                        <p className="text-sm text-text-secondary">{item.product?.brand || ''}</p>
                        <button
                          onClick={() => handleRemoveItem(item.id)}
                          className="text-sm text-error hover:text-error/80 mt-1 flex items-center"
                        >
                          <Trash2 className="h-4 w-4 mr-1" />
                          Remove
                        </button>
                      </div>
                    </div>

                    {/* Price */}
                    <div className="md:col-span-2 text-center">
                      <span className="font-medium text-text-primary">
                        {formatCurrency(item.price ?? item.product?.price)}
                      </span>
                    </div>

                    {/* Quantity */}
                    <div className="md:col-span-2 flex items-center justify-center">
                      <div className="flex items-center space-x-2">
                        <button
                          onClick={() => handleQuantityChange(item, item.quantity - 1)}
                          className="p-1 border border-secondary-300 rounded hover:bg-secondary-50 dark:border-secondary-600 dark:hover:bg-secondary-800 disabled:opacity-50"
                          disabled={item.quantity <= 1 || loading}
                        >
                          <Minus className="h-4 w-4" />
                        </button>
                        <span className="px-3 py-1 border border-secondary-300 rounded min-w-[40px] text-center dark:border-secondary-600 dark:bg-secondary-800">
                          {item.quantity}
                        </span>
                        <button
                          onClick={() => handleQuantityChange(item, item.quantity + 1)}
                          className="p-1 border border-secondary-300 rounded hover:bg-secondary-50 dark:border-secondary-600 dark:hover:bg-secondary-800 disabled:opacity-50"
                          disabled={item.quantity >= (item.product?.stockQuantity || 1) || loading}
                        >
                          <Plus className="h-4 w-4" />
                        </button>
                      </div>
                    </div>

                    {/* Total */}
                    <div className="md:col-span-2 text-right">
                      <span className="font-bold text-text-primary">
                        {formatCurrency(item.total ?? (item.price * item.quantity))}
                      </span>
                    </div>
                  </div>
                </div>
              ))}
            </div>

            {/* Footer Actions */}
            <div className="p-4 bg-secondary-50 dark:bg-secondary-800 border-t border-secondary-200 dark:border-secondary-700 flex justify-between items-center">
              <button
                onClick={handleClearCart}
                className="text-error hover:text-error/80 font-medium"
              >
                Clear Cart
              </button>
              <Link to="/products" className="btn-outline">
                Continue Shopping
              </Link>
            </div>
          </div>
        </div>

        {/* Order Summary */}
        <div className="lg:col-span-1">
          <div className="card p-6 sticky top-24">
            <h2 className="text-xl font-bold text-text-primary mb-4">Order Summary</h2>

            {/* Coupon */}
            {cart.couponCode ? (
              <div className="flex items-center justify-between bg-accent-50 dark:bg-accent-900/20 border border-accent-200 dark:border-accent-800 rounded-lg px-3 py-2 mb-4">
                <span className="flex items-center text-sm text-accent-700 dark:text-accent-300">
                  <Tag className="h-4 w-4 mr-1" /> {cart.couponCode}
                </span>
                <button onClick={handleRemoveCoupon} className="text-xs text-error hover:underline">Remove</button>
              </div>
            ) : (
              <form onSubmit={handleApplyCoupon} className="flex gap-2 mb-4">
                <input
                  type="text"
                  value={couponInput}
                  onChange={e => setCouponInput(e.target.value.toUpperCase())}
                  placeholder="Coupon code"
                  className="flex-1 px-3 py-2 border border-secondary-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                />
                <button type="submit" disabled={applyingCoupon || loading} className="btn-outline text-sm px-4">
                  {applyingCoupon ? '...' : 'Apply'}
                </button>
              </form>
            )}

            <div className="space-y-3 mb-6">
              <div className="flex justify-between">
                <span className="text-text-secondary">Subtotal</span>
                <span className="font-medium text-text-primary">{formatCurrency(cart.subtotal)}</span>
              </div>
              {cart.discount > 0 && (
                <div className="flex justify-between">
                  <span className="text-text-secondary">Discount</span>
                  <span className="font-medium text-accent-600 dark:text-accent-400">-{formatCurrency(cart.discount)}</span>
                </div>
              )}
              <div className="flex justify-between">
                <span className="text-text-secondary">Shipping</span>
                <span className="font-medium text-text-primary">
                  {cart.shipping === 0 ? 'FREE' : formatCurrency(cart.shipping)}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-text-secondary">Tax (18% GST)</span>
                <span className="font-medium text-text-primary">{formatCurrency(cart.tax)}</span>
              </div>
              <hr className="border-secondary-200 dark:border-secondary-700" />
              <div className="flex justify-between text-lg font-bold">
                <span className="text-text-primary">Total</span>
                <span className="text-primary-600 dark:text-primary-400">{formatCurrency(cart.total)}</span>
              </div>
            </div>

            <Link
              to="/checkout"
              className="w-full btn-primary text-center block"
            >
              Proceed to Checkout
            </Link>

            <p className="text-xs text-text-secondary text-center mt-4">
              Secure checkout with SSL encryption
            </p>
          </div>
        </div>
      </div>
    </div>
  )
}

export default CartPage
