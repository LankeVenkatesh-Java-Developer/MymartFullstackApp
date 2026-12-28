import { useState, useEffect } from 'react'
import { useParams, Link } from 'react-router-dom'
import { ArrowLeft, MapPin, CreditCard, Package, CheckCircle, Loader2, Truck, XCircle } from 'lucide-react'
import { orderService } from '../../services/api/orderService'
import { mapOrder, unwrap } from '../../utils/apiMappers'
import { formatCurrency, formatDateTime } from '../../utils/formatters'
import { toast } from 'react-toastify'

const orderTimeline = [
  { status: 'CREATED', label: 'Order Placed', icon: CheckCircle },
  { status: 'CONFIRMED', label: 'Confirmed', icon: CheckCircle },
  { status: 'PROCESSING', label: 'Processing', icon: Package },
  { status: 'SHIPPED', label: 'Shipped', icon: Truck },
  { status: 'DELIVERED', label: 'Delivered', icon: CheckCircle },
]

const statusOrder = ['CREATED', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED']

const getOrderStatusColor = (status) => {
  const colors = {
    CREATED: 'bg-blue-100 dark:bg-blue-900 text-blue-800 dark:text-blue-200',
    CONFIRMED: 'bg-indigo-100 dark:bg-indigo-900 text-indigo-800 dark:text-indigo-200',
    PROCESSING: 'bg-yellow-100 dark:bg-yellow-900 text-yellow-800 dark:text-yellow-200',
    SHIPPED: 'bg-purple-100 dark:bg-purple-900 text-purple-800 dark:text-purple-200',
    OUT_FOR_DELIVERY: 'bg-orange-100 dark:bg-orange-900 text-orange-800 dark:text-orange-200',
    DELIVERED: 'bg-green-100 dark:bg-green-900 text-green-800 dark:text-green-200',
    CANCELLED: 'bg-red-100 dark:bg-red-900 text-red-800 dark:text-red-200',
    RETURNED: 'bg-gray-100 dark:bg-gray-800 text-gray-800 dark:text-gray-200',
  }
  return colors[status] || 'bg-secondary-100 text-text-secondary'
}

const OrderDetailsPage = () => {
  const { id } = useParams()
  const [order, setOrder] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [showCancelModal, setShowCancelModal] = useState(false)
  const [cancelReason, setCancelReason] = useState('')
  const [cancelling, setCancelling] = useState(false)

  useEffect(() => {
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const res = await orderService.getOrderById(id)
        setOrder(mapOrder(unwrap(res)))
      } catch (err) {
        setError(err.apiMessage || err.message || 'Failed to load order')
      } finally {
        setLoading(false)
      }
    }
    load()
  }, [id])

  const canCancelOrder = () => {
    if (!order) return false
    return ['CREATED', 'PAYMENT_PENDING', 'CONFIRMED'].includes(order.status)
  }

  const handleCancelOrder = async () => {
    setCancelling(true)
    try {
      const res = await orderService.cancelOrder(order.id, cancelReason || undefined)
      setOrder(mapOrder(unwrap(res)))
      setShowCancelModal(false)
      setCancelReason('')
      toast.success('Order cancelled successfully')
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to cancel order')
    } finally {
      setCancelling(false)
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center py-24">
        <Loader2 className="h-10 w-10 animate-spin text-primary-600 dark:text-primary-400" />
      </div>
    )
  }

  if (error || !order) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-16 text-center">
        <p className="text-error text-lg mb-4">{error || 'Order not found'}</p>
        <Link to="/orders" className="btn-primary">Back to Orders</Link>
      </div>
    )
  }

  const currentStepIndex = order.status === 'CANCELLED' || order.status === 'RETURNED'
    ? -1
    : Math.max(0, statusOrder.indexOf(order.status))

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      {/* Header */}
      <div className="flex items-center justify-between mb-8">
        <div>
          <Link to="/orders" className="flex items-center text-text-secondary hover:text-primary-600 dark:hover:text-primary-400 mb-2">
            <ArrowLeft className="h-4 w-4 mr-2" />
            Back to Orders
          </Link>
          <h1 className="text-3xl font-bold text-text-primary">Order {order.orderNumber || order.displayId}</h1>
          <p className="text-text-secondary mt-1">Placed on {formatDateTime(order.createdAt)}</p>
        </div>
        <div className="flex items-center space-x-4">
          <span className={`px-4 py-2 rounded-full text-sm font-medium ${getOrderStatusColor(order.status)}`}>
            {order.status.replace('_', ' ')}
          </span>
          {canCancelOrder() && (
            <button
              onClick={() => setShowCancelModal(true)}
              className="btn-outline text-error border-error hover:bg-error hover:text-white"
            >
              Cancel Order
            </button>
          )}
        </div>
      </div>

      {order.status === 'CANCELLED' && (
        <div className="bg-red-50 dark:bg-red-900/20 border border-red-200 dark:border-red-800 text-red-700 dark:text-red-300 px-4 py-3 rounded-lg mb-6 flex items-center">
          <XCircle className="h-5 w-5 mr-2" />
          This order has been cancelled.
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Main Content */}
        <div className="lg:col-span-2 space-y-6">
          {/* Order Timeline */}
          {order.status !== 'CANCELLED' && order.status !== 'RETURNED' && (
            <div className="card p-6">
              <h2 className="text-xl font-bold text-text-primary mb-6">Order Status</h2>
              <div className="flex items-center justify-between">
                {orderTimeline.map((step, index) => {
                  const Icon = step.icon
                  const isCompleted = index <= currentStepIndex
                  const isCurrent = index === currentStepIndex

                  return (
                    <div key={step.status} className="flex flex-col items-center flex-1">
                      <div className={`
                        w-12 h-12 rounded-full flex items-center justify-center mb-2
                        ${isCompleted ? 'bg-accent-600 text-white dark:bg-accent-500' : 'bg-secondary-200 dark:bg-secondary-700 text-text-secondary'}
                        ${isCurrent ? 'ring-4 ring-accent-200 dark:ring-accent-800' : ''}
                      `}>
                        <Icon className="h-6 w-6" />
                      </div>
                      <span className={`text-xs text-center ${isCompleted ? 'text-text-primary font-medium' : 'text-text-secondary'}`}>
                        {step.label}
                      </span>
                    </div>
                  )
                })}
              </div>
            </div>
          )}

          {/* Order Items */}
          <div className="card p-6">
            <h2 className="text-xl font-bold text-text-primary mb-4">Order Items</h2>
            <div className="space-y-4">
              {order.items.map((item) => (
                <div key={item.productId} className="flex items-center space-x-4 p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
                  <div className="w-16 h-16 bg-secondary-200 dark:bg-secondary-700 rounded-lg flex items-center justify-center overflow-hidden">
                    {item.image ? (
                      <img src={item.image} alt={item.productName} className="w-full h-full object-cover" />
                    ) : (
                      <span className="text-xs text-text-secondary text-center px-2">
                        {(item.productName || '').substring(0, 10)}...
                      </span>
                    )}
                  </div>
                  <div className="flex-1">
                    <h3 className="font-medium text-text-primary">{item.productName}</h3>
                    <p className="text-sm text-text-secondary">Quantity: {item.quantity}</p>
                  </div>
                  <span className="font-bold text-text-primary">
                    {formatCurrency(item.total ?? (item.price * item.quantity))}
                  </span>
                </div>
              ))}
            </div>
          </div>

          {/* Delivery Address */}
          {order.address && (
            <div className="card p-6">
              <h2 className="text-xl font-bold text-text-primary mb-4 flex items-center">
                <MapPin className="h-5 w-5 mr-2" />
                Delivery Address
              </h2>
              <div className="text-text-secondary">
                <p className="font-medium text-text-primary">{order.address.fullName}</p>
                <p>{order.address.mobile}</p>
                <p>{order.address.addressLine1}</p>
                {order.address.addressLine2 && <p>{order.address.addressLine2}</p>}
                <p>{order.address.city}, {order.address.state} - {order.address.postalCode}</p>
                <p>{order.address.country}</p>
              </div>
            </div>
          )}
        </div>

        {/* Sidebar */}
        <div className="lg:col-span-1 space-y-6">
          {/* Order Summary */}
          <div className="card p-6">
            <h2 className="text-xl font-bold text-text-primary mb-4">Order Summary</h2>
            <div className="space-y-3">
              <div className="flex justify-between">
                <span className="text-text-secondary">Subtotal</span>
                <span className="font-medium text-text-primary">{formatCurrency(order.subtotal)}</span>
              </div>
              {order.discount > 0 && (
                <div className="flex justify-between">
                  <span className="text-text-secondary">Discount</span>
                  <span className="font-medium text-accent-600 dark:text-accent-400">-{formatCurrency(order.discount)}</span>
                </div>
              )}
              <div className="flex justify-between">
                <span className="text-text-secondary">Shipping</span>
                <span className="font-medium text-text-primary">
                  {order.shipping === 0 ? 'FREE' : formatCurrency(order.shipping)}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-text-secondary">Tax</span>
                <span className="font-medium text-text-primary">{formatCurrency(order.tax)}</span>
              </div>
              <hr className="border-secondary-200 dark:border-secondary-700" />
              <div className="flex justify-between text-lg font-bold">
                <span className="text-text-primary">Total</span>
                <span className="text-primary-600 dark:text-primary-400">{formatCurrency(order.total)}</span>
              </div>
            </div>
          </div>

          {/* Payment Info */}
          <div className="card p-6">
            <h2 className="text-xl font-bold text-text-primary mb-4 flex items-center">
              <CreditCard className="h-5 w-5 mr-2" />
              Payment Information
            </h2>
            <div className="space-y-2 text-sm">
              <div className="flex justify-between">
                <span className="text-text-secondary">Method</span>
                <span className="font-medium text-text-primary">{(order.paymentMethod || '').replace('_', ' ')}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-text-secondary">Status</span>
                <span className={`font-medium ${order.paymentStatus === 'PAID' ? 'text-accent-600 dark:text-accent-400' : 'text-yellow-600 dark:text-yellow-400'}`}>
                  {order.paymentStatus}
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Cancel Order Modal */}
      {showCancelModal && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
          <div className="bg-surface rounded-lg p-6 max-w-md w-full mx-4">
            <h3 className="text-xl font-bold text-text-primary mb-4">Cancel Order</h3>
            <p className="text-text-secondary mb-4">
              Are you sure you want to cancel this order? This action cannot be undone.
            </p>
            <textarea
              value={cancelReason}
              onChange={(e) => setCancelReason(e.target.value)}
              placeholder="Reason for cancellation (optional)"
              className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary mb-4"
              rows={3}
            />
            <div className="flex justify-end space-x-3">
              <button
                onClick={() => setShowCancelModal(false)}
                className="btn-outline"
              >
                Keep Order
              </button>
              <button
                onClick={handleCancelOrder}
                disabled={cancelling}
                className="btn-primary bg-error hover:bg-error/80 disabled:opacity-50"
              >
                {cancelling ? 'Cancelling...' : 'Cancel Order'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

export default OrderDetailsPage
