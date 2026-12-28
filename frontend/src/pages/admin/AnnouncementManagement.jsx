import { useState, useEffect, useCallback } from 'react'
import { announcementService } from '../../services/api/announcementService'
import { unwrap } from '../../utils/apiMappers'
import { formatDateTime } from '../../utils/formatters'
import { Plus, Pencil, Trash2, Power, Loader2, X } from 'lucide-react'
import { toast } from 'react-toastify'

const CATEGORIES = ['GENERAL', 'PROMOTIONAL', 'IMPORTANT', 'DELIVERY', 'PLATFORM']

const emptyForm = {
  title: '', message: '', category: 'GENERAL', priority: 0,
  redirectUrl: '', active: true, startDate: '', endDate: '',
}

const AnnouncementManagement = () => {
  const [announcements, setAnnouncements] = useState([])
  const [loading, setLoading] = useState(true)
  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [form, setForm] = useState(emptyForm)
  const [saving, setSaving] = useState(false)

  const loadAnnouncements = useCallback(async () => {
    try {
      const res = await announcementService.getAdminAnnouncements()
      setAnnouncements(unwrap(res) || [])
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to load announcements')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { void Promise.resolve().then(loadAnnouncements) }, [loadAnnouncements])

  const openCreate = () => {
    setEditingId(null)
    setForm(emptyForm)
    setShowForm(true)
  }

  const openEdit = (a) => {
    setEditingId(a.id)
    setForm({
      title: a.title || '',
      message: a.message || '',
      category: a.category || 'GENERAL',
      priority: a.priority ?? 0,
      redirectUrl: a.redirectUrl || '',
      active: a.active,
      startDate: a.startDate ? a.startDate.slice(0, 16) : '',
      endDate: a.endDate ? a.endDate.slice(0, 16) : '',
    })
    setShowForm(true)
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      const payload = {
        title: form.title.trim(),
        message: form.message.trim(),
        category: form.category,
        priority: Number(form.priority) || 0,
        redirectUrl: form.redirectUrl || undefined,
        active: form.active,
        startDate: form.startDate ? new Date(form.startDate).toISOString() : null,
        endDate: form.endDate ? new Date(form.endDate).toISOString() : null,
      }
      if (editingId) {
        await announcementService.updateAnnouncement(editingId, payload)
        toast.success('Announcement updated')
      } else {
        await announcementService.createAnnouncement(payload)
        toast.success('Announcement created')
      }
      setShowForm(false)
      loadAnnouncements()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to save announcement')
    } finally {
      setSaving(false)
    }
  }

  const handleToggle = async (a) => {
    try {
      await announcementService.setAnnouncementStatus(a.id, !a.active)
      toast.success(`Announcement ${a.active ? 'deactivated' : 'activated'}`)
      loadAnnouncements()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to toggle announcement')
    }
  }

  const handleDelete = async (a) => {
    if (!window.confirm(`Delete announcement "${a.title}"?`)) return
    try {
      await announcementService.deleteAnnouncement(a.id)
      toast.success('Announcement deleted')
      loadAnnouncements()
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to delete announcement')
    }
  }

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-3xl font-bold text-text-primary">Announcements</h1>
          <p className="text-text-secondary mt-1">Manage the scrolling announcement ticker on the homepage</p>
        </div>
        <button onClick={openCreate} className="btn-primary flex items-center">
          <Plus className="h-4 w-4 mr-2" /> Add Announcement
        </button>
      </div>

      {loading ? (
        <div className="flex justify-center py-12">
          <Loader2 className="h-8 w-8 animate-spin text-primary-600" />
        </div>
      ) : announcements.length === 0 ? (
        <div className="card p-12 text-center text-text-secondary">
          No announcements yet. Add one to show messages in the homepage ticker.
        </div>
      ) : (
        <div className="card overflow-hidden">
          <table className="w-full text-sm">
            <thead className="bg-secondary-50 dark:bg-secondary-800 text-left">
              <tr>
                <th className="px-4 py-3 font-semibold text-text-primary">Title</th>
                <th className="px-4 py-3 font-semibold text-text-primary">Message</th>
                <th className="px-4 py-3 font-semibold text-text-primary">Category</th>
                <th className="px-4 py-3 font-semibold text-text-primary">Priority</th>
                <th className="px-4 py-3 font-semibold text-text-primary">Status</th>
                <th className="px-4 py-3 font-semibold text-text-primary">Schedule</th>
                <th className="px-4 py-3 font-semibold text-text-primary text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-secondary-200 dark:divide-secondary-700">
              {announcements.map((a) => (
                <tr key={a.id} className="hover:bg-secondary-50 dark:hover:bg-secondary-800/50">
                  <td className="px-4 py-3 font-medium text-text-primary">{a.title}</td>
                  <td className="px-4 py-3 text-text-secondary max-w-xs truncate">{a.message}</td>
                  <td className="px-4 py-3">
                    <span className="px-2 py-1 rounded text-xs font-semibold bg-primary-100 text-primary-800 dark:bg-primary-900/60 dark:text-primary-300">
                      {a.category}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-text-secondary">{a.priority}</td>
                  <td className="px-4 py-3">
                    <span className={`px-2 py-1 rounded text-xs font-semibold ${a.active ? 'bg-success/10 text-success' : 'bg-secondary-200 text-secondary-600 dark:bg-secondary-700 dark:text-secondary-300'}`}>
                      {a.active ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-xs text-text-secondary">
                    {a.startDate || a.endDate ? (
                      <>
                        {a.startDate && <div>From {formatDateTime(a.startDate)}</div>}
                        {a.endDate && <div>To {formatDateTime(a.endDate)}</div>}
                      </>
                    ) : (
                      'Always'
                    )}
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex items-center justify-end gap-1">
                      <button onClick={() => openEdit(a)} className="p-2 text-text-secondary hover:text-primary-600" title="Edit">
                        <Pencil className="h-4 w-4" />
                      </button>
                      <button onClick={() => handleToggle(a)} className="p-2 text-text-secondary hover:text-primary-600" title={a.active ? 'Deactivate' : 'Activate'}>
                        <Power className="h-4 w-4" />
                      </button>
                      <button onClick={() => handleDelete(a)} className="p-2 text-text-secondary hover:text-error" title="Delete">
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {showForm && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
          <div className="bg-surface rounded-lg shadow-xl w-full max-w-2xl max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between p-6 border-b border-secondary-200 dark:border-secondary-700">
              <h2 className="text-xl font-bold text-text-primary">{editingId ? 'Edit Announcement' : 'Create Announcement'}</h2>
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
                <label className="label">Message *</label>
                <textarea value={form.message} onChange={(e) => setForm({ ...form, message: e.target.value })} required rows={3} className="input-field" />
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="label">Category *</label>
                  <select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} className="input-field">
                    {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
                  </select>
                </div>
                <div>
                  <label className="label">Priority (higher shows first)</label>
                  <input type="number" value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })} className="input-field" />
                </div>
              </div>
              <div>
                <label className="label">Redirect URL</label>
                <input type="url" value={form.redirectUrl} onChange={(e) => setForm({ ...form, redirectUrl: e.target.value })} placeholder="https://... or /products" className="input-field" />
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
              <div className="flex items-center gap-2">
                <input type="checkbox" id="ann-active" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} className="rounded" />
                <label htmlFor="ann-active" className="text-sm text-text-primary">Active</label>
              </div>
              <div className="flex justify-end gap-3 pt-4">
                <button type="button" onClick={() => setShowForm(false)} className="btn-outline">Cancel</button>
                <button type="submit" disabled={saving} className="btn-primary flex items-center">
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

export default AnnouncementManagement
