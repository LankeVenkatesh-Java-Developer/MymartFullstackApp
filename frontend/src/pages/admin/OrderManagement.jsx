import { useState, useEffect } from 'react'
import { useSelector, useDispatch } from 'react-redux'
import { fetchAdminOrders, updateOrderStatus } from '../../store/slices/ordersSlice'
import { formatCurrency, formatDate, getOrderStatusColor } from '../../utils/formatters'
import { Search, Eye, X, Loader2 } from 'lucide-react'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import { toast } from 'react-toastify'

const OrderManagement = () => {
  const dispatch = useDispatch()
  const { adminOrders, loading, error } = useSelector(state => state.orders)
  const [searchTerm, setSearchTerm] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [dateFilter, setDateFilter] = useState('')
  const [selectedOrder, setSelectedOrder] = useState(null)
  const [statusUpdateConfirm, setStatusUpdateConfirm] = useState({ isOpen: false, orderId: null, newStatus: null })

  useEffect(() => {
    const params = {
      search: searchTerm,
      status: statusFilter || undefined,
      date: dateFilter || undefined,
    }
    dispatch(fetchAdminOrders(params))
  }, [dispatch, searchTerm, statusFilter, dateFilter])

  const filteredOrders = adminOrders.filter(order => {
    const matchesSearch = order.orderNumber?.toLowerCase().includes(searchTerm.toLowerCase()) ||
                         order.customerName?.toLowerCase().includes(searchTerm.toLowerCase()) ||
                         order.customerEmail?.toLowerCase().includes(searchTerm.toLowerCase())
    const matchesStatus = !statusFilter || order.status === statusFilter
    const matchesDate = !dateFilter || order.createdAt?.startsWith(dateFilter)
    
    return matchesSearch && matchesStatus && matchesDate
  })

  const orderStatuses = [
    'CREATED',
    'PAYMENT_PENDING',
    'CONFIRMED',
    'PROCESSING',
    'SHIPPED',
    'OUT_FOR_DELIVERY',
    'DELIVERED',
    'CANCELLED',
    'PAYMENT_FAILED',
    'REFUNDED',
  ]

  const handleStatusUpdate = (orderId, newStatus) => {
    setStatusUpdateConfirm({ isOpen: true, orderId, newStatus })
  }

  const confirmStatusUpdate = async () => {
    try {
      await dispatch(updateOrderStatus({
        id: statusUpdateConfirm.orderId,
        status: statusUpdateConfirm.newStatus
      })).unwrap()
      toast.success('Order status updated successfully')
    } catch (err) {
      toast.error(err.message || 'Failed to update order status')
    }
    setStatusUpdateConfirm({ isOpen: false, orderId: null, newStatus: null })
    setSelectedOrder(null)
  }

  const getValidNextStatuses = (currentStatus) => {
    const transitions = {
      CREATED: ['PAYMENT_PENDING', 'CONFIRMED', 'CANCELLED'],
      PAYMENT_PENDING: ['CONFIRMED', 'PAYMENT_FAILED', 'CANCELLED'],
      CONFIRMED: ['PROCESSING', 'CANCELLED'],
      PROCESSING: ['SHIPPED', 'CANCELLED'],
      SHIPPED: ['OUT_FOR_DELIVERY', 'DELIVERED'],
      OUT_FOR_DELIVERY: ['DELIVERED'],
      DELIVERED: [],
      CANCELLED: [],
      PAYMENT_FAILED: ['PAYMENT_PENDING', 'CANCELLED'],
      REFUNDED: [],
    }
    return transitions[currentStatus] || []
  }

  if (loading && adminOrders.length === 0) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="h-8 w-8 animate-spin text-primary-600 dark:text-primary-400" />
      </div>
    )
  }

  if (error) {
    return (
      <div className="card p-6 text-center">
        <p className="text-error mb-4">{error}</p>
        <button onClick={() => dispatch(fetchAdminOrders())} className="btn-primary">
          Retry
        </button>
      </div>
    )
  }

  return (
    <div>
      <div className="mb-6">
        <h1 className="text-3xl font-bold text-text-primary">Order Management</h1>
        <p className="text-text-secondary mt-1">Manage customer orders</p>
      </div>

      {/* Filters */}
      <div className="card p-4 mb-6">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <div className="relative">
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
            onChange={(e) => setStatusFilter(e.target.value)}
            className="px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
          >
            <option value="">All Statuses</option>
            {orderStatuses.map((status) => (
              <option key={status} value={status}>
                {status.replace('_', ' ')}
              </option>
            ))}
          </select>
          <input
            type="date"
            value={dateFilter}
            onChange={(e) => setDateFilter(e.target.value)}
            className="px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
          />
        </div>
      </div>

      {/* Orders Table */}
      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full min-w-[800px]">
            <thead className="bg-secondary-50 dark:bg-secondary-800">
              <tr>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Order ID</th>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Customer</th>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Date</th>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Items</th>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Total</th>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Status</th>
                <th className="px-4 py-3 text-right text-xs font-medium text-text-secondary uppercase tracking-wider">Actions</th>
              </tr>
            </thead>
            <tbody className="bg-surface divide-y divide-secondary-200 dark:divide-secondary-700">
              {filteredOrders.length === 0 ? (
                <tr>
                  <td colSpan="7" className="px-4 py-8 text-center text-text-secondary">
                    No orders found
                  </td>
                </tr>
              ) : (
                filteredOrders.map((order) => (
                  <tr key={order.id} className="hover:bg-secondary-50 dark:hover:bg-secondary-800">
                    <td className="px-4 py-3 whitespace-nowrap">
                      <span className="text-sm font-medium text-text-primary">{order.orderNumber}</span>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <div className="text-sm text-text-primary">
                        {order.customerName || 'Customer'}
                      </div>
                      <div className="text-sm text-text-secondary">{order.mobile || order.customerEmail}</div>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap text-sm text-text-secondary">
                      {formatDate(order.createdAt)}
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap text-sm text-text-primary">
                      {order.items?.length || 0} items
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <span className="text-sm font-medium text-text-primary">{formatCurrency(order.total)}</span>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <span className={`px-2 py-1 rounded-full text-xs font-medium ${getOrderStatusColor(order.status)}`}>
                        {order.status?.replace('_', ' ')}
                      </span>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap text-right text-sm font-medium">
                      <button
                        onClick={() => setSelectedOrder(order)}
                        className="text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300"
                      >
                        <Eye className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Order Details Modal */}
      {selectedOrder && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-surface rounded-lg p-6 max-w-4xl w-full max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between mb-6">
              <h2 className="text-2xl font-bold text-text-primary">Order Details</h2>
              <button
                onClick={() => setSelectedOrder(null)}
                className="p-2 text-text-secondary hover:text-text-primary"
              >
                <X className="h-6 w-6" />
              </button>
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              {/* Order Info */}
              <div className="space-y-4">
                <div>
                  <h3 className="font-semibold text-text-primary mb-2">Order Information</h3>
                  <div className="space-y-2 text-sm">
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Order ID:</span>
                      <span className="font-medium text-text-primary">{selectedOrder.orderNumber}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Date:</span>
                      <span className="font-medium text-text-primary">{formatDate(selectedOrder.createdAt)}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Status:</span>
                      <span className={`px-2 py-1 rounded-full text-xs font-medium ${getOrderStatusColor(selectedOrder.status)}`}>
                        {selectedOrder.status?.replace('_', ' ')}
                      </span>
                    </div>
                  </div>
                </div>

                <div>
                  <h3 className="font-semibold text-text-primary mb-2">Customer Information</h3>
                  <div className="space-y-2 text-sm">
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Name:</span>
                      <span className="font-medium text-text-primary">
                        {selectedOrder.customerName || 'Customer'}
                      </span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Mobile:</span>
                      <span className="font-medium text-text-primary">{selectedOrder.mobile}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Email:</span>
                      <span className="font-medium text-text-primary">{selectedOrder.customerEmail}</span>
                    </div>
                  </div>
                </div>

                <div>
                  <h3 className="font-semibold text-text-primary mb-2">Payment Information</h3>
                  <div className="space-y-2 text-sm">
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Method:</span>
                      <span className="font-medium text-text-primary">{selectedOrder.paymentMethod?.replace('_', ' ')}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Status:</span>
                      <span className={`font-medium ${selectedOrder.paymentStatus === 'PAID' ? 'text-accent-600 dark:text-accent-400' : 'text-yellow-600 dark:text-yellow-400'}`}>
                        {selectedOrder.paymentStatus}
                      </span>
                    </div>
                  </div>
                </div>
              </div>

              {/* Order Items & Summary */}
              <div className="space-y-4">
                <div>
                  <h3 className="font-semibold text-text-primary mb-2">Order Items</h3>
                  <div className="space-y-2">
                    {selectedOrder.items?.map((item) => (
                      <div key={item.id} className="flex justify-between text-sm py-2 border-b border-secondary-100 dark:border-secondary-700">
                        <div>
                          <p className="font-medium text-text-primary">{item.productName}</p>
                          <p className="text-text-secondary">Qty: {item.quantity}</p>
                        </div>
                        <span className="font-medium text-text-primary">
                          {formatCurrency(item.price * item.quantity)}
                        </span>
                      </div>
                    ))}
                  </div>
                </div>

                <div>
                  <h3 className="font-semibold text-text-primary mb-2">Order Summary</h3>
                  <div className="space-y-2 text-sm">
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Subtotal:</span>
                      <span className="font-medium text-text-primary">{formatCurrency(selectedOrder.subtotal)}</span>
                    </div>
                    {selectedOrder.discount > 0 && (
                      <div className="flex justify-between">
                        <span className="text-text-secondary">Discount:</span>
                        <span className="font-medium text-accent-600 dark:text-accent-400">-{formatCurrency(selectedOrder.discount)}</span>
                      </div>
                    )}
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Shipping:</span>
                      <span className="font-medium text-text-primary">
                        {selectedOrder.shipping === 0 ? 'FREE' : formatCurrency(selectedOrder.shipping)}
                      </span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-text-secondary">Tax:</span>
                      <span className="font-medium text-text-primary">{formatCurrency(selectedOrder.tax)}</span>
                    </div>
                    <hr className="border-secondary-200 dark:border-secondary-700" />
                    <div className="flex justify-between font-bold">
                      <span className="text-text-primary">Total:</span>
                      <span className="text-primary-600 dark:text-primary-400">{formatCurrency(selectedOrder.total)}</span>
                    </div>
                  </div>
                </div>

                {/* Status Update */}
                {getValidNextStatuses(selectedOrder.status).length > 0 && (
                  <div>
                    <h3 className="font-semibold text-text-primary mb-2">Update Status</h3>
                    <div className="flex flex-wrap gap-2">
                      {getValidNextStatuses(selectedOrder.status).map((status) => (
                        <button
                          key={status}
                          onClick={() => handleStatusUpdate(selectedOrder.id, status)}
                          className="px-3 py-1 bg-primary-600 text-white text-sm rounded-lg hover:bg-primary-700 dark:bg-primary-500 dark:hover:bg-primary-400"
                        >
                          {status.replace('_', ' ')}
                        </button>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Status Update Confirmation Dialog */}
      <ConfirmDialog
        isOpen={statusUpdateConfirm.isOpen}
        onClose={() => setStatusUpdateConfirm({ isOpen: false, orderId: null, newStatus: null })}
        onConfirm={confirmStatusUpdate}
        title="Update Order Status"
        message={`Are you sure you want to update the order status to ${statusUpdateConfirm.newStatus?.replace('_', ' ')}?`}
        confirmText="Update"
        cancelText="Cancel"
        type="info"
      />
    </div>
  )
}

export default OrderManagement
