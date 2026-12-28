import { useState, useEffect, useCallback } from 'react'
import { couponService } from '../../services/api/couponService'
import { unwrap } from '../../utils/apiMappers'
import { formatDateTime, formatCurrency } from '../../utils/formatters'
import { Plus, Pencil, Trash2, Power, Loader2, X } from 'lucide-react'
import { toast } from 'react-toastify'

const emptyForm = {
  code: '', description: '', discountType: 'PERCENTAGE', discountValue: '',
  minOrderAmount: '', maxDiscount: '', usageLimit: '',
  startDate: '', endDate: '', active: true,
}

const CouponManagement = () => {
  const [coupons, setCoupons] = useState([])
  const [loading, setLoading] = useState(true)
  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [form, setForm] = useState(emptyForm)
  const [saving, setSaving] = useState(false)

  const loadCoupons = useCallback(async () => {
    setLoading(true)
    try {
      const res = await couponService.getCoupons()
      setCoupons(unwrap(res) || [])
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to load coupons')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { void Promise.resolve().then(loadCoupons) }, [loadCoupons])

  const openCreate = () => {
    setEditingId(null)
    setForm(emptyForm)
    setShowForm(true)
  }

  const openEdit = (c) => {
    setEditingId(c.id)
    setForm({
      code: c.code,
      description: c.description || '',
      discountType: c.discountType,
      discountValue: c.discountValue,
      minOrderAmount: c.minOrderAmount ?? '',
      maxDiscount: c.maxDiscount ?? '',
      usageLimit: c.usageLimit ?? '',
      startDate: c.startDate ? c.startDate.slice(0, 16) : '',
      endDate: c.endDate ? c.endDate.slice(0, 16) : '',
      active: c.active,
    })
    setShowForm(true)
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      const payload = {
        code: form.code.trim().toUpperCase(),
        description: form.description || undefined,
        discountType: form.discountType,
        discountValue: Number(form.discountValue),
        minOrderAmount: form.minOrderAmount === '' ? 0 : Number(form.minOrderAmount),
        maxDiscount: form.maxDiscount === '' ? null : Number(form.maxDiscount),
        usageLimit: form.usageLimit === '' ? null : Number(form.usageLimit),
        startDate: form.startDate ? new Date(form.startDate).toISOString() : null,
        endDate: form.endDate ? new Date(form.endDate).toISOString() : null,
        active: form.active,
      }
      if (editingId) {
        await couponService.updateCoupon(editingId, payload)
        toast.success('Coupon updated')
      } else {
        await couponService.createCoupon(payload)
        toast.success('Coupon created')
      }
      setShowForm(false)
      loadCoupons()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to save coupon')
    } finally {
      setSaving(false)
    }
  }

  const handleToggle = async (c) => {
    try {
      await couponService.toggleCoupon(c.id)
      toast.success(`Coupon ${c.active ? 'deactivated' : 'activated'}`)
      loadCoupons()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to toggle coupon')
    }
  }

  const handleDelete = async (c) => {
    if (!window.confirm(`Delete coupon ${c.code}?`)) return
    try {
      await couponService.deleteCoupon(c.id)
      toast.success('Coupon deleted')
      loadCoupons()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to delete coupon')
    }
  }

  const discountLabel = (c) =>
    c.discountType === 'PERCENTAGE' ? `${c.discountValue}% off` : `${formatCurrency(c.discountValue)} off`

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-3xl font-bold text-text-primary">Coupons</h1>
          <p className="text-text-secondary mt-1">Create and manage discount coupons</p>
        </div>
        <button onClick={openCreate} className="btn-primary flex items-center">
          <Plus className="h-4 w-4 mr-2" /> New Coupon
        </button>
      </div>

      {showForm && (
        <div className="card p-6 mb-6">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-xl font-bold text-text-primary">{editingId ? 'Edit Coupon' : 'Create Coupon'}</h2>
            <button onClick={() => setShowForm(false)} className="text-text-secondary hover:text-text-primary">
              <X className="h-5 w-5" />
            </button>
          </div>
          <form onSubmit={handleSubmit} className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">Code *</label>
              <input required value={form.code} onChange={e => setForm(p => ({ ...p, code: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                placeholder="e.g. DIWALI20" />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">Description</label>
              <input value={form.description} onChange={e => setForm(p => ({ ...p, description: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary" />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">Discount Type *</label>
              <select value={form.discountType} onChange={e => setForm(p => ({ ...p, discountType: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary">
                <option value="PERCENTAGE">Percentage (%)</option>
                <option value="FIXED">Fixed Amount (₹)</option>
              </select>
            </div>
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">
                {form.discountType === 'PERCENTAGE' ? 'Discount % *' : 'Discount ₹ *'}
              </label>
              <input required type="number" step="0.01" min="0.01" value={form.discountValue}
                onChange={e => setForm(p => ({ ...p, discountValue: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary" />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">Min Order Amount (₹)</label>
              <input type="number" step="0.01" min="0" value={form.minOrderAmount}
                onChange={e => setForm(p => ({ ...p, minOrderAmount: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary" />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">Max Discount (₹, optional)</label>
              <input type="number" step="0.01" min="0" value={form.maxDiscount}
                onChange={e => setForm(p => ({ ...p, maxDiscount: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary" />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">Usage Limit (optional)</label>
              <input type="number" min="1" value={form.usageLimit}
                onChange={e => setForm(p => ({ ...p, usageLimit: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary" />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">Start Date</label>
              <input type="datetime-local" value={form.startDate}
                onChange={e => setForm(p => ({ ...p, startDate: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary" />
            </div>
            <div>
              <label className="block text-sm font-medium text-text-primary mb-1">End Date</label>
              <input type="datetime-local" value={form.endDate}
                onChange={e => setForm(p => ({ ...p, endDate: e.target.value }))}
                className="w-full px-3 py-2 border border-secondary-300 rounded-lg dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary" />
            </div>
            <div className="flex items-end">
              <label className="flex items-center space-x-2 text-sm text-text-primary">
                <input type="checkbox" checked={form.active}
                  onChange={e => setForm(p => ({ ...p, active: e.target.checked }))} />
                <span>Active</span>
              </label>
            </div>
            <div className="md:col-span-3 flex justify-end space-x-3">
              <button type="button" onClick={() => setShowForm(false)} className="btn-outline">Cancel</button>
              <button type="submit" disabled={saving} className="btn-primary flex items-center disabled:opacity-50">
                {saving && <Loader2 className="animate-spin h-4 w-4 mr-2" />}
                {editingId ? 'Update Coupon' : 'Create Coupon'}
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="card p-6">
        {loading ? (
          <div className="flex justify-center py-12"><Loader2 className="animate-spin h-8 w-8 text-primary-600" /></div>
        ) : coupons.length === 0 ? (
          <p className="text-center text-text-secondary py-12">No coupons yet. Create your first coupon.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-secondary-200 dark:border-secondary-700 text-left text-text-secondary">
                  <th className="py-3 pr-4">Code</th>
                  <th className="py-3 pr-4">Discount</th>
                  <th className="py-3 pr-4">Min Order</th>
                  <th className="py-3 pr-4">Usage</th>
                  <th className="py-3 pr-4">Validity</th>
                  <th className="py-3 pr-4">Status</th>
                  <th className="py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {coupons.map(c => (
                  <tr key={c.id} className="border-b border-secondary-100 dark:border-secondary-800">
                    <td className="py-3 pr-4">
                      <div className="font-mono font-semibold text-text-primary">{c.code}</div>
                      {c.description && <div className="text-xs text-text-secondary">{c.description}</div>}
                    </td>
                    <td className="py-3 pr-4 text-text-primary">{discountLabel(c)}</td>
                    <td className="py-3 pr-4 text-text-secondary">{formatCurrency(c.minOrderAmount)}</td>
                    <td className="py-3 pr-4 text-text-secondary">
                      {c.usedCount}{c.usageLimit ? ` / ${c.usageLimit}` : ''}
                    </td>
                    <td className="py-3 pr-4 text-text-secondary text-xs">
                      {c.startDate || c.endDate ? (
                        <>
                          {c.startDate ? formatDateTime(c.startDate) : '—'}<br />
                          {c.endDate ? formatDateTime(c.endDate) : '—'}
                        </>
                      ) : 'Always'}
                    </td>
                    <td className="py-3 pr-4">
                      <span className={`px-2 py-1 rounded-full text-xs font-medium ${
                        c.currentlyValid
                          ? 'bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200'
                          : 'bg-secondary-100 text-secondary-600 dark:bg-secondary-700 dark:text-secondary-300'
                      }`}>
                        {c.currentlyValid ? 'Valid' : c.active ? 'Inactive period' : 'Disabled'}
                      </span>
                    </td>
                    <td className="py-3 text-right space-x-2">
                      <button onClick={() => openEdit(c)} className="p-1.5 text-text-secondary hover:text-primary-600" title="Edit">
                        <Pencil className="h-4 w-4" />
                      </button>
                      <button onClick={() => handleToggle(c)} className="p-1.5 text-text-secondary hover:text-warning" title={c.active ? 'Deactivate' : 'Activate'}>
                        <Power className="h-4 w-4" />
                      </button>
                      <button onClick={() => handleDelete(c)} className="p-1.5 text-text-secondary hover:text-error" title="Delete">
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  )
}

export default CouponManagement
