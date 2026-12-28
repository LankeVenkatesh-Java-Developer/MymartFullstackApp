import { useState, useEffect, useCallback } from 'react'
import { adminPaymentService } from '../../services/api/adminPaymentService'
import { formatCurrency } from '../../utils/formatters'
import {
  CreditCard, CheckCircle2, XCircle, Clock, DollarSign, RotateCcw,
  Search, Download, Eye, Loader2, ChevronLeft, ChevronRight, Filter
} from 'lucide-react'
import { toast } from 'react-toastify'

const STATUS_COLORS = {
  SUCCESS: 'bg-accent-100 text-accent-800 dark:bg-accent-900 dark:text-accent-200',
  FAILED: 'bg-error/10 text-error',
  PENDING: 'bg-warning/10 text-warning',
  REFUND_PENDING: 'bg-warning/10 text-warning',
  PARTIALLY_REFUNDED: 'bg-primary-100 text-primary-800 dark:bg-primary-900 dark:text-primary-200',
  REFUNDED: 'bg-secondary-100 text-text-secondary dark:bg-secondary-800',
}

const PaymentManagementPage = () => {
  const [payments, setPayments] = useState([])
  const [pagination, setPagination] = useState({ page: 1, limit: 10, total: 0, totalPages: 0 })
  const [stats, setStats] = useState(null)
  const [loading, setLoading] = useState(true)
  const [filters, setFilters] = useState({
    status: '', method: '', search: '', startDate: '', endDate: '',
  })
  const [showFilters, setShowFilters] = useState(false)
  const [selectedPayment, setSelectedPayment] = useState(null)
  const [refundModal, setRefundModal] = useState({ open: false, payment: null, amount: '', reason: '' })
  const [refunding, setRefunding] = useState(false)

  const loadData = useCallback(async (page = 1) => {
    setLoading(true)
    try {
      const params = {
        page,
        limit: pagination.limit,
        ...(filters.status && { status: filters.status }),
        ...(filters.method && { method: filters.method }),
        ...(filters.search && { search: filters.search }),
        ...(filters.startDate && { startDate: new Date(filters.startDate).toISOString() }),
        ...(filters.endDate && { endDate: new Date(filters.endDate + 'T23:59:59').toISOString() }),
      }
      const [paymentsRes, statsRes] = await Promise.all([
        adminPaymentService.getPayments(params),
        adminPaymentService.getStatistics(),
      ])
      const p = paymentsRes.data
      setPayments(p?.content || [])
      setPagination({ page: p?.page || 1, limit: p?.limit || 10, total: p?.total || 0, totalPages: p?.totalPages || 0 })
      setStats(statsRes.data)
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to load payments')
    } finally {
      setLoading(false)
    }
  }, [filters, pagination.limit])

  useEffect(() => {
    void Promise.resolve().then(() => loadData(1))
  }, [loadData])

  const handleFilterChange = (e) => {
    setFilters(prev => ({ ...prev, [e.target.name]: e.target.value }))
  }

  const applyFilters = () => loadData(1)
  const resetFilters = () => {
    setFilters({ status: '', method: '', search: '', startDate: '', endDate: '' })
  }

  const openRefundModal = (payment) => {
    const remaining = Number(payment.amount) - Number(payment.refundAmount || 0)
    setRefundModal({ open: true, payment, amount: remaining.toFixed(2), reason: '' })
  }

  const handleRefund = async () => {
    const amount = Number(refundModal.amount)
    const remaining = Number(refundModal.payment.amount) - Number(refundModal.payment.refundAmount || 0)
    if (!amount || amount <= 0 || amount > remaining) {
      toast.error(`Refund amount must be between 0 and ${formatCurrency(remaining)}`)
      return
    }
    setRefunding(true)
    try {
      await adminPaymentService.refundPayment(refundModal.payment.id, {
        amount,
        reason: refundModal.reason || 'Admin initiated refund',
      })
      toast.success('Refund initiated successfully')
      setRefundModal({ open: false, payment: null, amount: '', reason: '' })
      loadData(pagination.page)
    } catch (err) {
      toast.error(err.apiMessage || 'Refund failed')
    } finally {
      setRefunding(false)
    }
  }

  const exportCSV = () => {
    const headers = ['Transaction ID', 'Order ID', 'Customer', 'Method', 'Razorpay Payment ID', 'Amount', 'Currency', 'Status', 'Date']
    const rows = payments.map(p => [
      p.paymentNumber, p.orderNumber, p.customerName || '', p.method || '',
      p.gatewayPaymentId || '', p.amount, p.currency, p.status,
      p.createdAt ? new Date(p.createdAt).toLocaleString() : '',
    ])
    const csv = [headers, ...rows].map(r => r.map(c => `"${String(c).replace(/"/g, '""')}"`).join(',')).join('\n')
    const blob = new Blob([csv], { type: 'text/csv' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `payments-${new Date().toISOString().slice(0, 10)}.csv`
    a.click()
    URL.revokeObjectURL(url)
  }

  const kpis = [
    { label: 'Total Transactions', value: stats?.totalTransactions ?? 0, icon: CreditCard, color: 'text-primary-600 dark:text-primary-400' },
    { label: 'Successful', value: stats?.successfulPayments ?? 0, icon: CheckCircle2, color: 'text-accent-600 dark:text-accent-400' },
    { label: 'Failed', value: stats?.failedPayments ?? 0, icon: XCircle, color: 'text-error' },
    { label: 'Pending', value: stats?.pendingPayments ?? 0, icon: Clock, color: 'text-warning' },
    { label: 'Total Revenue', value: formatCurrency(stats?.totalRevenue ?? 0), icon: DollarSign, color: 'text-primary-600 dark:text-primary-400' },
    { label: 'Total Refunds', value: formatCurrency(stats?.totalRefunds ?? 0), icon: RotateCcw, color: 'text-warning' },
  ]

  return (
    <div>
      <div className="mb-8 flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold text-text-primary">Payments</h1>
          <p className="text-text-secondary mt-1">Monitor transactions, refunds and revenue</p>
        </div>
        <button onClick={exportCSV} className="btn-outline flex items-center">
          <Download className="h-4 w-4 mr-2" /> Export CSV
        </button>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4 mb-8">
        {kpis.map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="card p-4">
            <Icon className={`h-6 w-6 ${color} mb-2`} />
            <p className="text-2xl font-bold text-text-primary">{value}</p>
            <p className="text-xs text-text-secondary">{label}</p>
          </div>
        ))}
      </div>

      {/* Filters */}
      <div className="card p-4 mb-6">
        <div className="flex flex-wrap items-center gap-3">
          <div className="relative flex-1 min-w-[200px]">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-text-secondary" />
            <input
              type="text"
              name="search"
              value={filters.search}
              onChange={handleFilterChange}
              onKeyDown={e => e.key === 'Enter' && applyFilters()}
              placeholder="Search by order, transaction, customer..."
              className="w-full pl-10 pr-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary text-sm"
            />
          </div>
          <button onClick={() => setShowFilters(!showFilters)} className="btn-outline flex items-center text-sm">
            <Filter className="h-4 w-4 mr-2" /> Filters
          </button>
          <button onClick={applyFilters} className="btn-primary text-sm">Apply</button>
          <button onClick={resetFilters} className="btn-outline text-sm">Reset</button>
        </div>

        {showFilters && (
          <div className="grid grid-cols-2 md:grid-cols-4 gap-3 mt-4 pt-4 border-t border-secondary-200 dark:border-secondary-700">
            <select name="status" value={filters.status} onChange={handleFilterChange} className="px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary text-sm">
              <option value="">All Statuses</option>
              {['PENDING', 'SUCCESS', 'FAILED', 'REFUND_PENDING', 'PARTIALLY_REFUNDED', 'REFUNDED'].map(s => (
                <option key={s} value={s}>{s.replace(/_/g, ' ')}</option>
              ))}
            </select>
            <select name="method" value={filters.method} onChange={handleFilterChange} className="px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary text-sm">
              <option value="">All Methods</option>
              {['UPI', 'CREDIT_CARD', 'DEBIT_CARD', 'NET_BANKING', 'WALLET', 'COD'].map(m => (
                <option key={m} value={m}>{m.replace(/_/g, ' ')}</option>
              ))}
            </select>
            <input type="date" name="startDate" value={filters.startDate} onChange={handleFilterChange} className="px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary text-sm" />
            <input type="date" name="endDate" value={filters.endDate} onChange={handleFilterChange} className="px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary text-sm" />
          </div>
        )}
      </div>

      {/* Table */}
      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-secondary-50 dark:bg-secondary-800">
              <tr>
                <th className="px-4 py-3 text-left font-semibold text-text-secondary">Transaction</th>
                <th className="px-4 py-3 text-left font-semibold text-text-secondary">Order</th>
                <th className="px-4 py-3 text-left font-semibold text-text-secondary">Customer</th>
                <th className="px-4 py-3 text-left font-semibold text-text-secondary">Method</th>
                <th className="px-4 py-3 text-left font-semibold text-text-secondary">Razorpay ID</th>
                <th className="px-4 py-3 text-right font-semibold text-text-secondary">Amount</th>
                <th className="px-4 py-3 text-left font-semibold text-text-secondary">Status</th>
                <th className="px-4 py-3 text-left font-semibold text-text-secondary">Date</th>
                <th className="px-4 py-3 text-right font-semibold text-text-secondary">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-secondary-100 dark:divide-secondary-800">
              {loading ? (
                <tr><td colSpan="9" className="px-4 py-12 text-center"><Loader2 className="h-6 w-6 animate-spin mx-auto text-primary-600" /></td></tr>
              ) : payments.length === 0 ? (
                <tr><td colSpan="9" className="px-4 py-12 text-center text-text-secondary">No payments found</td></tr>
              ) : payments.map(p => (
                <tr key={p.id} className="hover:bg-secondary-50 dark:hover:bg-secondary-800/50">
                  <td className="px-4 py-3 font-medium text-text-primary">{p.paymentNumber}</td>
                  <td className="px-4 py-3 text-text-secondary">{p.orderNumber}</td>
                  <td className="px-4 py-3 text-text-secondary">{p.customerName || '-'}</td>
                  <td className="px-4 py-3 text-text-secondary">{p.method?.replace(/_/g, ' ') || '-'}</td>
                  <td className="px-4 py-3 text-text-secondary text-xs">{p.gatewayPaymentId || '-'}</td>
                  <td className="px-4 py-3 text-right font-medium text-text-primary">{formatCurrency(p.amount)}</td>
                  <td className="px-4 py-3">
                    <span className={`px-2 py-1 rounded-full text-xs font-medium ${STATUS_COLORS[p.status] || 'bg-secondary-100 text-text-secondary'}`}>
                      {p.status?.replace(/_/g, ' ')}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-text-secondary text-xs">{p.createdAt ? new Date(p.createdAt).toLocaleString() : '-'}</td>
                  <td className="px-4 py-3 text-right space-x-2">
                    <button onClick={() => setSelectedPayment(p)} className="p-1.5 text-text-secondary hover:text-primary-600" title="View">
                      <Eye className="h-4 w-4" />
                    </button>
                    {(p.status === 'SUCCESS' || p.status === 'PARTIALLY_REFUNDED') && (
                      <button onClick={() => openRefundModal(p)} className="p-1.5 text-text-secondary hover:text-warning" title="Refund">
                        <RotateCcw className="h-4 w-4" />
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {/* Pagination */}
        {pagination.totalPages > 1 && (
          <div className="flex items-center justify-between px-4 py-3 border-t border-secondary-200 dark:border-secondary-700">
            <p className="text-sm text-text-secondary">{pagination.total} transactions</p>
            <div className="flex items-center space-x-2">
              <button onClick={() => loadData(pagination.page - 1)} disabled={pagination.page <= 1} className="p-2 rounded-lg hover:bg-secondary-100 dark:hover:bg-secondary-800 disabled:opacity-50">
                <ChevronLeft className="h-4 w-4" />
              </button>
              <span className="text-sm text-text-primary">{pagination.page} / {pagination.totalPages}</span>
              <button onClick={() => loadData(pagination.page + 1)} disabled={pagination.page >= pagination.totalPages} className="p-2 rounded-lg hover:bg-secondary-100 dark:hover:bg-secondary-800 disabled:opacity-50">
                <ChevronRight className="h-4 w-4" />
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Detail Modal */}
      {selectedPayment && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" onClick={() => setSelectedPayment(null)}>
          <div className="card p-6 w-full max-w-lg" onClick={e => e.stopPropagation()}>
            <h3 className="text-lg font-bold text-text-primary mb-4">Transaction Details</h3>
            <div className="space-y-2 text-sm">
              {[
                ['Transaction ID', selectedPayment.paymentNumber],
                ['Order', selectedPayment.orderNumber],
                ['Customer', selectedPayment.customerName],
                ['Gateway', selectedPayment.gateway],
                ['Razorpay Order ID', selectedPayment.gatewayOrderId],
                ['Razorpay Payment ID', selectedPayment.gatewayPaymentId],
                ['Amount', `${formatCurrency(selectedPayment.amount)} ${selectedPayment.currency}`],
                ['Refunded', formatCurrency(selectedPayment.refundAmount || 0)],
                ['Method', selectedPayment.method?.replace(/_/g, ' ')],
                ['Status', selectedPayment.status?.replace(/_/g, ' ')],
                ['Signature Verified', selectedPayment.signatureVerified ? 'Yes' : 'No'],
                ['Failure Reason', selectedPayment.failureReason],
                ['Date', selectedPayment.createdAt ? new Date(selectedPayment.createdAt).toLocaleString() : '-'],
              ].map(([k, v]) => v != null && v !== '' && (
                <div key={k} className="flex justify-between">
                  <span className="text-text-secondary">{k}</span>
                  <span className="font-medium text-text-primary text-right">{v}</span>
                </div>
              ))}
            </div>
            <div className="flex justify-end mt-6">
              <button onClick={() => setSelectedPayment(null)} className="btn-outline">Close</button>
            </div>
          </div>
        </div>
      )}

      {/* Refund Modal */}
      {refundModal.open && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" onClick={() => setRefundModal({ open: false, payment: null, amount: '', reason: '' })}>
          <div className="card p-6 w-full max-w-md" onClick={e => e.stopPropagation()}>
            <h3 className="text-lg font-bold text-text-primary mb-2">Initiate Refund</h3>
            <p className="text-sm text-text-secondary mb-4">
              Payment {refundModal.payment?.paymentNumber} — {formatCurrency(refundModal.payment?.amount)}
            </p>
            <div className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-text-secondary mb-1">Refund Amount (₹)</label>
                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  value={refundModal.amount}
                  onChange={e => setRefundModal(prev => ({ ...prev, amount: e.target.value }))}
                  className="w-full px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary"
                />
                <p className="text-xs text-text-secondary mt-1">
                  Remaining refundable: {formatCurrency(Number(refundModal.payment?.amount || 0) - Number(refundModal.payment?.refundAmount || 0))}
                </p>
              </div>
              <div>
                <label className="block text-sm font-medium text-text-secondary mb-1">Reason</label>
                <textarea
                  value={refundModal.reason}
                  onChange={e => setRefundModal(prev => ({ ...prev, reason: e.target.value }))}
                  rows="2"
                  className="w-full px-3 py-2 border border-secondary-300 dark:border-secondary-600 rounded-lg bg-surface text-text-primary"
                  placeholder="Reason for refund"
                />
              </div>
            </div>
            <div className="flex justify-end space-x-3 mt-6">
              <button onClick={() => setRefundModal({ open: false, payment: null, amount: '', reason: '' })} className="btn-outline">Cancel</button>
              <button onClick={handleRefund} disabled={refunding} className="btn-primary flex items-center disabled:opacity-50">
                {refunding && <Loader2 className="h-4 w-4 mr-2 animate-spin" />}
                {refunding ? 'Processing...' : 'Confirm Refund'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

export default PaymentManagementPage
