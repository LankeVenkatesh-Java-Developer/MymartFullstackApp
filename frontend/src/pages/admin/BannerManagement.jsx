import { useState, useEffect, useCallback } from 'react'
import { bannerService } from '../../services/api/bannerService'
import { productService } from '../../services/api/productService'
import { unwrap } from '../../utils/apiMappers'
import { formatDateTime } from '../../utils/formatters'
import { Plus, Pencil, Trash2, Power, Loader2, X } from 'lucide-react'
import { toast } from 'react-toastify'

const emptyForm = {
  title: '', description: '', imageUrl: '', redirectUrl: '',
  displayOrder: 0, active: true, startDate: '', endDate: '',
}

const unwrapUploadUrl = (res) => {
  const data = res?.data
  if (Array.isArray(data) && data.length) return data[0]
  if (typeof data === 'string') return data
  return data?.url || data?.imageUrl || ''
}

const BannerManagement = () => {
  const [banners, setBanners] = useState([])
  const [loading, setLoading] = useState(true)
  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [form, setForm] = useState(emptyForm)
  const [saving, setSaving] = useState(false)
  const [uploadingImage, setUploadingImage] = useState(false)

  const loadBanners = useCallback(async () => {
    try {
      const res = await bannerService.getAdminBanners()
      setBanners(unwrap(res) || [])
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to load banners')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let active = true
    bannerService.getAdminBanners()
      .then((res) => { if (active) setBanners(unwrap(res) || []) })
      .catch((err) => toast.error(err.apiMessage || 'Failed to load banners'))
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  const openCreate = () => {
    setEditingId(null)
    setForm(emptyForm)
    setShowForm(true)
  }

  const openEdit = (b) => {
    setEditingId(b.id)
    setForm({
      title: b.title || '',
      description: b.description || '',
      imageUrl: b.imageUrl || '',
      redirectUrl: b.redirectUrl || '',
      displayOrder: b.displayOrder ?? 0,
      active: b.active,
      startDate: b.startDate ? b.startDate.slice(0, 16) : '',
      endDate: b.endDate ? b.endDate.slice(0, 16) : '',
    })
    setShowForm(true)
  }

  const handleImageUpload = async (e) => {
    const file = e.target.files?.[0]
    if (!file) return
    setUploadingImage(true)
    try {
      const res = await productService.uploadImage(file, 'banners')
      const url = unwrapUploadUrl(res)
      setForm(prev => ({ ...prev, imageUrl: url }))
      toast.success('Banner image uploaded')
    } catch (err) {
      toast.error(err.apiMessage || err.message || 'Failed to upload image')
    } finally {
      setUploadingImage(false)
      e.target.value = ''
    }
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      const payload = {
        title: form.title.trim(),
        description: form.description || undefined,
        imageUrl: form.imageUrl.trim(),
        redirectUrl: form.redirectUrl || undefined,
        displayOrder: Number(form.displayOrder) || 0,
        active: form.active,
        startDate: form.startDate ? new Date(form.startDate).toISOString() : null,
        endDate: form.endDate ? new Date(form.endDate).toISOString() : null,
      }
      if (editingId) {
        await bannerService.updateBanner(editingId, payload)
        toast.success('Banner updated')
      } else {
        await bannerService.createBanner(payload)
        toast.success('Banner created')
      }
      setShowForm(false)
      loadBanners()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to save banner')
    } finally {
      setSaving(false)
    }
  }

  const handleToggle = async (b) => {
    try {
      await bannerService.setBannerStatus(b.id, !b.active)
      toast.success(`Banner ${b.active ? 'deactivated' : 'activated'}`)
      loadBanners()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to toggle banner')
    }
  }

  const handleDelete = async (b) => {
    if (!window.confirm(`Delete banner "${b.title}"?`)) return
    try {
      await bannerService.deleteBanner(b.id)
      toast.success('Banner deleted')
      loadBanners()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to delete banner')
    }
  }

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-3xl font-bold text-text-primary">Banners</h1>
          <p className="text-text-secondary mt-1">Manage homepage promotional banners</p>
        </div>
        <button onClick={openCreate} className="btn-primary flex items-center">
          <Plus className="h-4 w-4 mr-2" /> Add Banner
        </button>
      </div>

      {loading ? (
        <div className="flex justify-center py-12">
          <Loader2 className="h-8 w-8 animate-spin text-primary-600" />
        </div>
      ) : banners.length === 0 ? (
        <div className="card p-12 text-center text-text-secondary">
          No banners yet. Create one to feature promotions on the homepage.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-6">
          {banners.map((b) => (
            <div key={b.id} className="card overflow-hidden">
              <div className="relative h-40 bg-secondary-100 dark:bg-secondary-800">
                <img src={b.imageUrl} alt={b.title} className="w-full h-full object-cover" />
                <span className={`absolute top-2 right-2 px-2 py-1 rounded text-xs font-semibold ${b.active ? 'bg-success/90 text-white' : 'bg-secondary-600/90 text-white'}`}>
                  {b.active ? 'Active' : 'Inactive'}
                </span>
              </div>
              <div className="p-4">
                <h3 className="font-semibold text-text-primary truncate">{b.title}</h3>
                {b.description && <p className="text-sm text-text-secondary mt-1 line-clamp-2">{b.description}</p>}
                <div className="text-xs text-text-secondary mt-2 space-y-1">
                  <p>Order: {b.displayOrder}</p>
                  {b.startDate && <p>Starts: {formatDateTime(b.startDate)}</p>}
                  {b.endDate && <p>Ends: {formatDateTime(b.endDate)}</p>}
                </div>
                <div className="flex items-center gap-2 mt-4">
                  <button onClick={() => openEdit(b)} className="btn-outline text-sm flex items-center px-3 py-1.5">
                    <Pencil className="h-3.5 w-3.5 mr-1" /> Edit
                  </button>
                  <button onClick={() => handleToggle(b)} className="btn-outline text-sm flex items-center px-3 py-1.5">
                    <Power className="h-3.5 w-3.5 mr-1" /> {b.active ? 'Deactivate' : 'Activate'}
                  </button>
                  <button onClick={() => handleDelete(b)} className="text-error hover:bg-error/10 rounded-lg p-2 ml-auto">
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {showForm && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
          <div className="bg-surface rounded-lg shadow-xl w-full max-w-2xl max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between p-6 border-b border-secondary-200 dark:border-secondary-700">
              <h2 className="text-xl font-bold text-text-primary">{editingId ? 'Edit Banner' : 'Create Banner'}</h2>
              <button onClick={() => setShowForm(false)} className="text-text-secondary hover:text-text-primary">
                <X className="h-5 w-5" />
              </button>
            </div>
            <form onSubmit={handleSubmit} className="p-6 space-y-4">
              <div>
                <label className="label">Title *</label>
                <input type="text" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required maxLength={150} className="input-field" />
              </div>
              <div>
                <label className="label">Description</label>
                <textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} rows={2} maxLength={500} className="input-field" />
              </div>
              <div>
                <label className="label">Banner Image *</label>
                <div className="flex gap-2">
                  <input
                    type="file"
                    accept="image/*"
                    onChange={handleImageUpload}
                    disabled={uploadingImage}
                    className="text-sm text-text-secondary file:mr-3 file:py-2 file:px-4 file:rounded-lg file:border-0 file:bg-primary-50 file:text-primary-700 dark:file:bg-primary-900/40 dark:file:text-primary-300"
                  />
                  {uploadingImage && <Loader2 className="h-5 w-5 animate-spin text-primary-600 self-center" />}
                </div>
                <div className="flex gap-2 mt-2">
                  <input
                    type="url"
                    value={form.imageUrl}
                    onChange={(e) => setForm({ ...form, imageUrl: e.target.value })}
                    placeholder="Or paste image URL"
                    required
                    className="input-field flex-1"
                  />
                </div>
                {form.imageUrl && (
                  <img src={form.imageUrl} alt="Preview" className="mt-2 w-48 h-28 object-cover rounded-lg border border-secondary-200 dark:border-secondary-700" />
                )}
              </div>
              <div>
                <label className="label">Redirect URL</label>
                <input type="url" value={form.redirectUrl} onChange={(e) => setForm({ ...form, redirectUrl: e.target.value })} placeholder="https://... or /products" className="input-field" />
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="label">Display Order</label>
                  <input type="number" value={form.displayOrder} onChange={(e) => setForm({ ...form, displayOrder: e.target.value })} className="input-field" />
                </div>
                <div className="flex items-end pb-2">
                  <label className="flex items-center gap-2 text-sm text-text-primary">
                    <input type="checkbox" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} className="rounded" />
                    Active
                  </label>
                </div>
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="label">Start Date</label>
                  <input type="datetime-local" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} className="input-field" />
                </div>
                <div>
                  <label className="label">End Date</label>
                  <input type="datetime-local" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} className="input-field" />
                </div>
              </div>
              <div className="flex justify-end gap-3 pt-4">
                <button type="button" onClick={() => setShowForm(false)} className="btn-outline">Cancel</button>
                <button type="submit" disabled={saving || uploadingImage} className="btn-primary flex items-center">
                  {saving && <Loader2 className="h-4 w-4 mr-2 animate-spin" />}
                  {editingId ? 'Update' : 'Create'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}

export default BannerManagement
