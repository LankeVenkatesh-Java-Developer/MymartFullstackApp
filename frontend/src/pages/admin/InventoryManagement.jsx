import { useState, useEffect, useCallback } from 'react'
import { inventoryService } from '../../services/api/inventoryService'
import { mapPage, mapProduct, unwrap } from '../../utils/apiMappers'
import { formatDateTime } from '../../utils/formatters'
import { Package, ArrowUpDown, AlertTriangle, Search, Loader2 } from 'lucide-react'
import { toast } from 'react-toastify'

const TX_TYPES = ['', 'RESERVATION', 'RELEASE', 'ADJUSTMENT', 'RETURN', 'DAMAGE', 'RESTOCK']

const InventoryManagement = () => {
  const [tab, setTab] = useState('transactions')

  // Transactions state
  const [transactions, setTransactions] = useState({ items: [], page: 1, limit: 20, total: 0, totalPages: 0 })
  const [txLoading, setTxLoading] = useState(true)
  const [filters, setFilters] = useState({ productId: '', orderId: '', type: '', search: '' })
  const [page, setPage] = useState(1)

  // Low stock state
  const [lowStock, setLowStock] = useState([])
  const [lowStockLoading, setLowStockLoading] = useState(false)

  // Adjust stock state
  const [adjustForm, setAdjustForm] = useState({ productId: '', quantity: '', reason: '' })
  const [adjusting, setAdjusting] = useState(false)

  const loadTransactions = useCallback(async () => {
    setTxLoading(true)
    try {
      const params = { page, limit: 20 }
      if (filters.productId) params.productId = filters.productId
      if (filters.orderId) params.orderId = filters.orderId
      if (filters.type) params.type = filters.type
      if (filters.search) params.search = filters.search
      const res = await inventoryService.getTransactions(params)
      setTransactions(mapPage(unwrap(res), t => t))
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to load transactions')
    } finally {
      setTxLoading(false)
    }
  }, [filters, page])

  const loadLowStock = useCallback(async () => {
    setLowStockLoading(true)
    try {
      const res = await inventoryService.getLowStock(5, 100)
      const list = unwrap(res) || []
      setLowStock(list.map(mapProduct))
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to load low stock')
    } finally {
      setLowStockLoading(false)
    }
  }, [])

  useEffect(() => {
    if (tab === 'transactions') void Promise.resolve().then(loadTransactions)
    if (tab === 'lowstock') void Promise.resolve().then(loadLowStock)
  }, [tab, loadTransactions, loadLowStock])

  const handleFilterChange = (key, value) => {
    setFilters(prev => ({ ...prev, [key]: value }))
    setPage(1)
  }

  const handleAdjust = async (e) => {
    e.preventDefault()
    const productId = Number(adjustForm.productId)
    const quantity = Number(adjustForm.quantity)
    if (!productId || !quantity || quantity === 0) {
      toast.error('Enter a valid product ID and non-zero quantity')
      return
    }
    setAdjusting(true)
    try {
      await inventoryService.adjustStock({
        productId,
        quantity,
        reason: adjustForm.reason || undefined,
      })
      toast.success('Stock adjusted successfully')
      setAdjustForm({ productId: '', quantity: '', reason: '' })
      loadTransactions()
      if (tab === 'lowstock') loadLowStock()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to adjust stock')
    } finally {
      setAdjusting(false)
    }
  }

  const typeBadge = (type) => {
    const colors = {
      RESERVATION: 'bg-blue-100 text-blue-800 dark:bg-blue-900 dark:text-blue-200',
      RELEASE: 'bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200',
      ADJUSTMENT: 'bg-purple-100 text-purple-800 dark:bg-purple-900 dark:text-purple-200',
      RETURN: 'bg-yellow-100 text-yellow-800 dark:bg-yellow-900 dark:text-yellow-200',
      DAMAGE: 'bg-red-100 text-red-800 dark:bg-red-900 dark:text-red-200',
      RESTOCK: 'bg-emerald-100 text-emerald-800 dark:bg-emerald-900 dark:text-emerald-200',
    }
    return colors[type] || 'bg-secondary-100 text-secondary-800 dark:bg-secondary-700 dark:text-secondary-200'
  }

  return (
    <div>
      <div className="mb-6">
        <h1 className="text-3xl font-bold text-text-primary">Inventory</h1>
        <p className="text-text-secondary mt-1">Stock transactions, adjustments and low-stock alerts</p>
      </div>

      {/* Tabs */}
      <div className="flex space-x-2 mb-6">
        {[
          { id: 'transactions', label: 'Transactions', icon: ArrowUpDown },
          { id: 'lowstock', label: 'Low Stock', icon: AlertTriangle },
          { id: 'adjust', label: 'Adjust Stock', icon: Package },
        ].map(t => (
          <button
            key={t.id}
            onClick={() => setTab(t.id)}
            className={`flex items-center px-4 py-2 rounded-lg font-medium transition-colors ${
              tab === t.id
                ? 'bg-primary-600 text-white dark:bg-primary-500'
                : 'bg-surface border border-secondary-200 text-text-secondary hover:bg-secondary-50 dark:border-secondary-700 dark:hover:bg-secondary-800'
            }`}
          >
            <t.icon className="h-4 w-4 mr-2" />
            {t.label}
          </button>
        ))}
      </div>

      {/* Transactions Tab */}
      {tab === 'transactions' && (
        <div className="card p-6">
          <div className="flex flex-wrap gap-3 mb-4">
            <div className="relative flex-1 min-w-[140px]">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-text-secondary" />
              <input
                type="text"
                placeholder="Search product / order..."
                value={filters.search}
                onChange={(e) => handleFilterChange('search', e.target.value)}
                className="w-full pl-9 pr-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
              />
            </div>
            <input
              type="number"
              placeholder="Product ID"
              value={filters.productId}
              onChange={(e) => handleFilterChange('productId', e.target.value)}
              className="w-32 px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
            />
            <input
              type="number"
              placeholder="Order ID"
              value={filters.orderId}
              onChange={(e) => handleFilterChange('orderId', e.target.value)}
              className="w-32 px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
            />
            <select
              value={filters.type}
              onChange={(e) => handleFilterChange('type', e.target.value)}
              className="px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
            >
              {TX_TYPES.map(t => <option key={t} value={t}>{t || 'All Types'}</option>)}
            </select>
          </div>

          {txLoading ? (
            <div className="flex justify-center py-12"><Loader2 className="animate-spin h-8 w-8 text-primary-600" /></div>
          ) : transactions.items.length === 0 ? (
            <p className="text-center text-text-secondary py-12">No inventory transactions found</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-secondary-200 dark:border-secondary-700 text-left text-text-secondary">
                    <th className="py-3 pr-4">Date</th>
                    <th className="py-3 pr-4">Product</th>
                    <th className="py-3 pr-4">Order</th>
                    <th className="py-3 pr-4">Type</th>
                    <th className="py-3 pr-4 text-right">Qty</th>
                    <th className="py-3 pr-4">Reference</th>
                    <th className="py-3">By</th>
                  </tr>
                </thead>
                <tbody>
                  {transactions.items.map(tx => (
                    <tr key={tx.id} className="border-b border-secondary-100 dark:border-secondary-800">
                      <td className="py-3 pr-4 text-text-secondary whitespace-nowrap">{formatDateTime(tx.createdAt)}</td>
                      <td className="py-3 pr-4">
                        <div className="font-medium text-text-primary">{tx.productName || `Product #${tx.productId}`}</div>
                        <div className="text-xs text-text-secondary">{tx.sku}</div>
                      </td>
                      <td className="py-3 pr-4 text-text-secondary">{tx.orderNumber || (tx.orderId ? `#${tx.orderId}` : '—')}</td>
                      <td className="py-3 pr-4">
                        <span className={`px-2 py-1 rounded-full text-xs font-medium ${typeBadge(tx.type)}`}>{tx.type}</span>
                      </td>
                      <td className={`py-3 pr-4 text-right font-semibold ${tx.quantity < 0 ? 'text-error' : 'text-success'}`}>
                        {tx.quantity > 0 ? `+${tx.quantity}` : tx.quantity}
                      </td>
                      <td className="py-3 pr-4 text-text-secondary">{tx.reference || '—'}</td>
                      <td className="py-3 text-text-secondary">{tx.createdBy || 'SYSTEM'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {transactions.totalPages > 1 && (
            <div className="flex justify-center items-center gap-3 mt-6">
              <button
                onClick={() => setPage(p => Math.max(1, p - 1))}
                disabled={page <= 1}
                className="px-4 py-2 border border-secondary-300 rounded-lg disabled:opacity-50 dark:border-secondary-600"
              >
                Previous
              </button>
              <span className="text-sm text-text-secondary">Page {transactions.page} of {transactions.totalPages}</span>
              <button
                onClick={() => setPage(p => Math.min(transactions.totalPages, p + 1))}
                disabled={page >= transactions.totalPages}
                className="px-4 py-2 border border-secondary-300 rounded-lg disabled:opacity-50 dark:border-secondary-600"
              >
                Next
              </button>
            </div>
          )}
        </div>
      )}

      {/* Low Stock Tab */}
      {tab === 'lowstock' && (
        <div className="card p-6">
          {lowStockLoading ? (
            <div className="flex justify-center py-12"><Loader2 className="animate-spin h-8 w-8 text-primary-600" /></div>
          ) : lowStock.length === 0 ? (
            <p className="text-center text-text-secondary py-12">No low-stock products (threshold: 5 units)</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-secondary-200 dark:border-secondary-700 text-left text-text-secondary">
                    <th className="py-3 pr-4">Product</th>
                    <th className="py-3 pr-4">SKU</th>
                    <th className="py-3 pr-4 text-right">Stock</th>
                    <th className="py-3 pr-4">Status</th>
                    <th className="py-3">Price</th>
                  </tr>
                </thead>
                <tbody>
                  {lowStock.map(p => (
                    <tr key={p.id} className="border-b border-secondary-100 dark:border-secondary-800">
                      <td className="py-3 pr-4 font-medium text-text-primary">{p.name}</td>
                      <td className="py-3 pr-4 text-text-secondary">{p.sku}</td>
                      <td className="py-3 pr-4 text-right">
                        <span className={`font-semibold ${p.stockQuantity <= 0 ? 'text-error' : 'text-warning'}`}>
                          {p.stockQuantity}
                        </span>
                      </td>
                      <td className="py-3 pr-4 text-text-secondary">{p.status}</td>
                      <td className="py-3 text-text-primary">₹{p.price}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Adjust Stock Tab */}
      {tab === 'adjust' && (
        <div className="card p-6 max-w-lg">
          <h2 className="text-xl font-bold text-text-primary mb-4">Manual Stock Adjustment</h2>
          <form onSubmit={handleAdjust} className="space-y-4">
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">Product ID</label>
              <input
                type="number"
                required
                value={adjustForm.productId}
                onChange={(e) => setAdjustForm(prev => ({ ...prev, productId: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                placeholder="e.g. 12"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">
                Quantity Delta <span className="text-text-secondary font-normal">(positive adds, negative removes)</span>
              </label>
              <input
                type="number"
                required
                value={adjustForm.quantity}
                onChange={(e) => setAdjustForm(prev => ({ ...prev, quantity: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                placeholder="e.g. 10 or -5"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">Reason (optional)</label>
              <input
                type="text"
                value={adjustForm.reason}
                onChange={(e) => setAdjustForm(prev => ({ ...prev, reason: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                placeholder="e.g. Damaged goods, stock count correction"
              />
            </div>
            <button
              type="submit"
              disabled={adjusting}
              className="btn-primary w-full flex items-center justify-center disabled:opacity-50"
            >
              {adjusting && <Loader2 className="animate-spin h-4 w-4 mr-2" />}
              Apply Adjustment
            </button>
          </form>
        </div>
      )}
    </div>
  )
}

export default InventoryManagement
