import { useState, useEffect, useCallback } from 'react'
import { adminService } from '../../services/api/adminService'
import { mapUser, mapOrder, mapPage, unwrap } from '../../utils/apiMappers'
import { formatDate, formatPhoneNumber, formatCurrency } from '../../utils/formatters'
import { Search, Eye, UserCheck, UserX, Loader2, ChevronLeft, ChevronRight } from 'lucide-react'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import { toast } from 'react-toastify'

const CustomerManagement = () => {
  const [customers, setCustomers] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [searchTerm, setSearchTerm] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [page, setPage] = useState(1)
  const [pagination, setPagination] = useState({ page: 1, limit: 10, total: 0, totalPages: 0 })
  const [selectedCustomer, setSelectedCustomer] = useState(null)
  const [customerOrders, setCustomerOrders] = useState([])
  const [ordersLoading, setOrdersLoading] = useState(false)
  const [statusToggleConfirm, setStatusToggleConfirm] = useState({ isOpen: false, customerId: null, newStatus: null })

  const loadCustomers = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const res = await adminService.getCustomers({
        search: searchTerm || undefined,
        status: statusFilter || undefined,
        page,
        limit: 10,
      })
      const data = mapPage(unwrap(res), mapUser)
      setCustomers(data.items)
      setPagination({ page: data.page, limit: data.limit, total: data.total, totalPages: data.totalPages })
    } catch (err) {
      setError(err.apiMessage || err.message || 'Failed to load customers')
    } finally {
      setLoading(false)
    }
  }, [searchTerm, statusFilter, page])

  useEffect(() => {
    const timer = setTimeout(loadCustomers, 300)
    return () => clearTimeout(timer)
  }, [loadCustomers])

  const handleToggleStatus = (customer) => {
    const newStatus = customer.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
    setStatusToggleConfirm({ isOpen: true, customer, newStatus })
  }

  const confirmStatusToggle = async () => {
    try {
      await adminService.updateCustomerStatus(statusToggleConfirm.customer.id, statusToggleConfirm.newStatus)
      toast.success(`Customer status updated to ${statusToggleConfirm.newStatus}`)
      await loadCustomers()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to update customer status')
    }
    setStatusToggleConfirm({ isOpen: false, customer: null, newStatus: null })
  }

  const openCustomerDetails = async (customer) => {
    setSelectedCustomer(customer)
    setOrdersLoading(true)
    setCustomerOrders([])
    try {
      const res = await adminService.getCustomerOrders(customer.id, { page: 1, limit: 20 })
      const data = mapPage(unwrap(res), mapOrder)
      setCustomerOrders(data.items)
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to load customer orders')
    } finally {
      setOrdersLoading(false)
    }
  }

  return (
    <div>
      <div className="mb-6">
        <h1 className="text-3xl font-bold text-text-primary">Customer Management</h1>
        <p className="text-text-secondary mt-1">Manage registered customers</p>
      </div>

      {/* Filters */}
      <div className="card p-4 mb-6">
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="relative">
            <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-5 w-5 text-text-secondary" />
            <input
              type="text"
              placeholder="Search customers..."
              value={searchTerm}
              onChange={(e) => { setSearchTerm(e.target.value); setPage(1); }}
              className="w-full pl-10 pr-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
            />
          </div>
          <select
            value={statusFilter}
            onChange={(e) => { setStatusFilter(e.target.value); setPage(1); }}
            className="px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
          >
            <option value="">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </select>
        </div>
      </div>

      {/* Customers Table */}
      <div className="card overflow-hidden">
        {loading ? (
          <div className="flex items-center justify-center py-16">
            <Loader2 className="h-8 w-8 animate-spin text-primary-600 dark:text-primary-400" />
          </div>
        ) : error ? (
          <div className="text-center py-12">
            <p className="text-error mb-4">{error}</p>
            <button onClick={loadCustomers} className="btn-primary">Retry</button>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[700px]">
              <thead className="bg-secondary-50 dark:bg-secondary-800">
                <tr>
                  <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Customer</th>
                  <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Contact</th>
                  <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Status</th>
                  <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Joined</th>
                  <th className="px-4 py-3 text-right text-xs font-medium text-text-secondary uppercase tracking-wider">Actions</th>
                </tr>
              </thead>
              <tbody className="bg-surface divide-y divide-secondary-200 dark:divide-secondary-700">
                {customers.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="px-4 py-12 text-center text-text-secondary">
                      No customers found
                    </td>
                  </tr>
                ) : customers.map((customer) => (
                  <tr key={customer.id} className="hover:bg-secondary-50 dark:hover:bg-secondary-800">
                    <td className="px-4 py-3 whitespace-nowrap">
                      <div className="flex items-center">
                        <div className="w-10 h-10 bg-primary-600 dark:bg-primary-500 rounded-full flex items-center justify-center mr-3">
                          <span className="text-white font-semibold text-sm">
                            {(customer.firstName || '?')[0]}{(customer.lastName || '?')[0]}
                          </span>
                        </div>
                        <div>
                          <div className="text-sm font-medium text-text-primary">
                            {customer.firstName} {customer.lastName}
                          </div>
                          <div className="text-sm text-text-secondary">{customer.email}</div>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <div className="text-sm text-text-primary">{formatPhoneNumber(customer.mobile)}</div>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <span className={`px-2 py-1 rounded-full text-xs font-medium ${
                        customer.status === 'ACTIVE'
                          ? 'bg-accent-100 dark:bg-accent-900 text-accent-800 dark:text-accent-200'
                          : 'bg-secondary-100 dark:bg-secondary-800 text-text-secondary'
                      }`}>
                        {customer.status}
                      </span>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap text-sm text-text-secondary">
                      {formatDate(customer.createdAt)}
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap text-right text-sm font-medium">
                      <button
                        onClick={() => openCustomerDetails(customer)}
                        className="text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300 mr-3"
                      >
                        <Eye className="h-4 w-4" />
                      </button>
                      <button
                        onClick={() => handleToggleStatus(customer)}
                        className={customer.status === 'ACTIVE' ? 'text-error hover:text-error/80' : 'text-accent-600 dark:text-accent-400 hover:text-accent-700'}
                      >
                        {customer.status === 'ACTIVE' ? (
                          <UserX className="h-4 w-4" />
                        ) : (
                          <UserCheck className="h-4 w-4" />
                        )}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Pagination */}
      {pagination.totalPages > 1 && (
        <div className="flex items-center justify-center mt-6 space-x-2">
          <button
            onClick={() => setPage(p => Math.max(1, p - 1))}
            disabled={page === 1}
            className="p-2 rounded-lg border border-secondary-300 disabled:opacity-50 disabled:cursor-not-allowed hover:bg-secondary-50 dark:border-secondary-600 dark:hover:bg-secondary-800"
          >
            <ChevronLeft className="h-5 w-5" />
          </button>
          <span className="px-4 py-2 text-sm text-text-secondary">
            Page {pagination.page} of {pagination.totalPages} ({pagination.total} customers)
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

      {/* Customer Details Modal */}
      {selectedCustomer && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <div className="bg-surface rounded-lg p-6 max-w-4xl w-full max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between mb-6">
              <h2 className="text-2xl font-bold text-text-primary">Customer Details</h2>
              <button
                onClick={() => setSelectedCustomer(null)}
                className="p-2 text-text-secondary hover:text-text-primary"
              >
                ×
              </button>
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              {/* Customer Info */}
              <div className="space-y-4">
                <div className="flex items-center space-x-4">
                  <div className="w-16 h-16 bg-primary-600 dark:bg-primary-500 rounded-full flex items-center justify-center">
                    <span className="text-white font-bold text-xl">
                      {(selectedCustomer.firstName || '?')[0]}{(selectedCustomer.lastName || '?')[0]}
                    </span>
                  </div>
                  <div>
                    <h3 className="text-xl font-bold text-text-primary">
                      {selectedCustomer.firstName} {selectedCustomer.lastName}
                    </h3>
                    <p className="text-text-secondary">{selectedCustomer.email}</p>
                  </div>
                </div>

                <div className="space-y-2">
                  <div className="flex justify-between">
                    <span className="text-text-secondary">Mobile:</span>
                    <span className="font-medium text-text-primary">{formatPhoneNumber(selectedCustomer.mobile)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-text-secondary">Status:</span>
                    <span className={`font-medium ${selectedCustomer.status === 'ACTIVE' ? 'text-accent-600 dark:text-accent-400' : 'text-error'}`}>
                      {selectedCustomer.status}
                    </span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-text-secondary">Joined:</span>
                    <span className="font-medium text-text-primary">{formatDate(selectedCustomer.createdAt)}</span>
                  </div>
                </div>
              </div>

              {/* Customer Orders */}
              <div>
                <h3 className="font-semibold text-text-primary mb-3">Order History</h3>
                <div className="space-y-2 max-h-64 overflow-y-auto">
                  {ordersLoading ? (
                    <div className="flex justify-center py-8">
                      <Loader2 className="h-6 w-6 animate-spin text-primary-600 dark:text-primary-400" />
                    </div>
                  ) : customerOrders.length === 0 ? (
                    <p className="text-text-secondary text-sm">No orders found</p>
                  ) : (
                    customerOrders.map((order) => (
                      <div key={order.id} className="flex justify-between items-center p-3 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
                        <div>
                          <p className="font-medium text-text-primary">{order.orderNumber || order.displayId}</p>
                          <p className="text-sm text-text-secondary">{formatDate(order.createdAt)}</p>
                        </div>
                        <div className="text-right">
                          <p className="font-bold text-text-primary">{formatCurrency(order.total)}</p>
                          <p className="text-sm text-text-secondary">{order.status}</p>
                        </div>
                      </div>
                    ))
                  )}
                </div>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Status Toggle Confirmation Dialog */}
      <ConfirmDialog
        isOpen={statusToggleConfirm.isOpen}
        onClose={() => setStatusToggleConfirm({ isOpen: false, customer: null, newStatus: null })}
        onConfirm={confirmStatusToggle}
        title="Update Customer Status"
        message={`Are you sure you want to set this customer to ${statusToggleConfirm.newStatus}?`}
        confirmText="Update"
        cancelText="Cancel"
        type="warning"
      />
    </div>
  )
}

export default CustomerManagement
