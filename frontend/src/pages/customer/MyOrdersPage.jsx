import { useState, useEffect, useCallback } from 'react'
import { Link } from 'react-router-dom'
import { Package, Search, Loader2, ChevronLeft, ChevronRight } from 'lucide-react'
import { orderService } from '../../services/api/orderService'
import { mapOrder, mapPage } from '../../utils/apiMappers'
import { formatCurrency, formatDate } from '../../utils/formatters'
import { toast } from 'react-toastify'

const orderStatuses = ['CREATED', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED', 'RETURNED']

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

const MyOrdersPage = () => {
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [searchTerm, setSearchTerm] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [page, setPage] = useState(1)
  const [pagination, setPagination] = useState({ page: 1, limit: 10, total: 0, totalPages: 0 })

  const loadOrders = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const res = await orderService.getOrders({
        status: statusFilter || undefined,
        page,
        limit: 10,
      })
      const data = mapPage(res?.data, mapOrder)
      setOrders(data.items)
      setPagination({ page: data.page, limit: data.limit, total: data.total, totalPages: data.totalPages })
    } catch (err) {
      setError(err.apiMessage || err.message || 'Failed to load orders')
    } finally {
      setLoading(false)
    }
  }, [statusFilter, page])

  useEffect(() => {
    loadOrders()
  }, [loadOrders])

  const filteredOrders = orders.filter(order =>
    !searchTerm ||
    order.orderNumber?.toLowerCase().includes(searchTerm.toLowerCase()) ||
    order.id?.toString().includes(searchTerm)
  )

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div className="flex items-center justify-between mb-8">
        <h1 className="text-3xl font-bold text-text-primary">My Orders</h1>
      </div>

      {/* Filters */}
      <div className="card p-4 mb-6">
        <div className="flex flex-col sm:flex-row gap-4">
          <div className="flex-1 relative">
            <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-5 w-5 text-text-secondary" />
            <input
              type="text"
              placeholder="Search orders..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="w-full pl-10 pr-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
            />
          </div>
          <select
            value={statusFilter}
            onChange={(e) => { setStatusFilter(e.target.value); setPage(1); }}
            className="px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
          >
            <option value="">All Statuses</option>
            {orderStatuses.map((status) => (
              <option key={status} value={status}>
                {status.replace('_', ' ')}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Orders List */}
      {loading ? (
        <div className="flex items-center justify-center py-16">
          <Loader2 className="h-8 w-8 animate-spin text-primary-600 dark:text-primary-400" />
        </div>
      ) : error ? (
        <div className="text-center py-12">
          <p className="text-error text-lg mb-4">{error}</p>
          <button onClick={loadOrders} className="btn-primary">Retry</button>
        </div>
      ) : filteredOrders.length === 0 ? (
        <div className="text-center py-12">
          <Package className="h-24 w-24 text-secondary-300 dark:text-secondary-600 mx-auto mb-4" />
          <h2 className="text-2xl font-bold text-text-primary mb-2">No orders found</h2>
          <p className="text-text-secondary mb-6">
            {searchTerm || statusFilter ? 'Try adjusting your filters' : 'Start shopping to see your orders here'}
          </p>
          <Link to="/products" className="btn-primary">
            Start Shopping
          </Link>
        </div>
      ) : (
        <>
          <div className="space-y-4">
            {filteredOrders.map((order) => (
              <div key={order.id} className="card p-6">
                <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                  {/* Order Info */}
                  <div className="flex-1">
                    <div className="flex items-center space-x-4 mb-2">
                      <h3 className="font-bold text-text-primary">{order.orderNumber || order.displayId}</h3>
                      <span className={`px-3 py-1 rounded-full text-xs font-medium ${getOrderStatusColor(order.status)}`}>
                        {order.status.replace('_', ' ')}
                      </span>
                    </div>
                    <p className="text-sm text-text-secondary mb-1">
                      Placed on {formatDate(order.createdAt)}
                    </p>
                    <p className="text-sm text-text-secondary">
                      {order.items.length} item{order.items.length > 1 ? 's' : ''} • {(order.paymentMethod || '').replace('_', ' ')}
                    </p>
                  </div>

                  {/* Order Total & Actions */}
                  <div className="flex flex-col sm:flex-row items-start sm:items-center space-y-2 sm:space-y-0 sm:space-x-4">
                    <div className="text-right">
                      <p className="text-lg font-bold text-text-primary">{formatCurrency(order.total)}</p>
                      <p className="text-sm text-text-secondary">
                        {order.paymentStatus === 'PAID' ? 'Paid' : 'Payment Pending'}
                      </p>
                    </div>
                    <Link
                      to={`/orders/${order.id}`}
                      className="btn-outline text-sm"
                    >
                      View Details
                    </Link>
                  </div>
                </div>

                {/* Order Items Preview */}
                <div className="mt-4 pt-4 border-t border-secondary-200 dark:border-secondary-700">
                  <div className="flex items-center space-x-4 overflow-x-auto">
                    {order.items.slice(0, 3).map((item) => (
                      <div key={item.productId} className="flex-shrink-0">
                        <div className="w-16 h-16 bg-secondary-100 dark:bg-secondary-800 rounded-lg flex items-center justify-center">
                          <span className="text-xs text-text-secondary text-center px-2">
                            {(item.productName || '').substring(0, 10)}...
                          </span>
                        </div>
                      </div>
                    ))}
                    {order.items.length > 3 && (
                      <div className="flex-shrink-0 w-16 h-16 bg-secondary-100 dark:bg-secondary-800 rounded-lg flex items-center justify-center">
                        <span className="text-sm text-text-secondary">
                          +{order.items.length - 3} more
                        </span>
                      </div>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>

          {/* Pagination */}
          {pagination.totalPages > 1 && (
            <div className="flex items-center justify-center mt-8 space-x-2">
              <button
                onClick={() => setPage(p => Math.max(1, p - 1))}
                disabled={page === 1}
                className="p-2 rounded-lg border border-secondary-300 disabled:opacity-50 disabled:cursor-not-allowed hover:bg-secondary-50 dark:border-secondary-600 dark:hover:bg-secondary-800"
              >
                <ChevronLeft className="h-5 w-5" />
              </button>
              <span className="px-4 py-2 text-sm text-text-secondary">
                Page {pagination.page} of {pagination.totalPages}
              </span>
              <button
                onClick={() => setPage(p => Math.min(pagination.totalPages, p + 1))}
                disabled={page === pagination.totalPages}
                className="p-2 rounded-lg border border-secondary-300 disabled:opacity-50 disabled:cursor-not-allowed hover:bg-secondary-50 dark:border-secondary-600 dark:hover:bg-secondary-800"
              >
                <ChevronRight className="h-5 w-5" />
              </button>
            </div>
          )}
        </>
      )}
    </div>
  )
}

export default MyOrdersPage
