import { useState, useEffect, useCallback } from 'react'
import { notificationService } from '../../services/api/notificationService'
import { mapNotification, unwrap } from '../../utils/apiMappers'
import { formatRelativeTime } from '../../utils/formatters'
import { Bell, Check, Package, Truck, XCircle, Tag, Loader2, Settings } from 'lucide-react'
import { toast } from 'react-toastify'

const CustomerNotifications = () => {
  const [notifications, setNotifications] = useState([])
  const [unreadCount, setUnreadCount] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [filter, setFilter] = useState('all')
  const [preferences, setPreferences] = useState(null)
  const [savingPrefs, setSavingPrefs] = useState(false)

  const loadNotifications = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const res = await notificationService.getNotifications({ page: 1, limit: 50 })
      const data = unwrap(res)
      const list = (data?.content || data?.notifications || data || []).map(mapNotification)
      setNotifications(list)
      setUnreadCount(list.filter(n => !n.read).length)
    } catch (err) {
      setError(err.apiMessage || err.message || 'Failed to load notifications')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void Promise.resolve().then(loadNotifications)
  }, [loadNotifications])

  useEffect(() => {
    notificationService.getNotificationPreferences()
      .then(res => setPreferences(unwrap(res)))
      .catch(() => setPreferences(null))
  }, [])

  const handlePrefChange = async (key, value) => {
    if (!preferences) return
    const updated = { ...preferences, [key]: value }
    setPreferences(updated)
    setSavingPrefs(true)
    try {
      await notificationService.updateNotificationPreferences(updated)
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to update preferences')
      setPreferences(preferences)
    } finally {
      setSavingPrefs(false)
    }
  }

  const getNotificationIcon = (type) => {
    switch (type) {
      case 'ORDER_CREATED':
        return <Package className="h-5 w-5 text-blue-500" />
      case 'ORDER_CONFIRMED':
        return <Check className="h-5 w-5 text-green-500" />
      case 'ORDER_SHIPPED':
        return <Truck className="h-5 w-5 text-indigo-500" />
      case 'ORDER_DELIVERED':
        return <Check className="h-5 w-5 text-emerald-500" />
      case 'ORDER_CANCELLED':
        return <XCircle className="h-5 w-5 text-red-500" />
      case 'SPECIAL_OFFER':
        return <Tag className="h-5 w-5 text-purple-500" />
      default:
        return <Bell className="h-5 w-5 text-text-secondary" />
    }
  }

  const filteredNotifications = notifications.filter(notification => {
    if (filter === 'unread') return !notification.read
    if (filter === 'read') return notification.read
    return true
  })

  const handleMarkAsRead = async (id) => {
    try {
      await notificationService.markAsRead(id)
      setNotifications(prev => prev.map(n => n.id === id ? { ...n, read: true } : n))
      setUnreadCount(prev => Math.max(0, prev - 1))
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to mark as read')
    }
  }

  const handleMarkAllAsRead = async () => {
    try {
      await notificationService.markAllAsRead()
      setNotifications(prev => prev.map(n => ({ ...n, read: true })))
      setUnreadCount(0)
      toast.success('All notifications marked as read')
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to mark all as read')
    }
  }

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-3xl font-bold text-text-primary">Notifications</h1>
          <p className="text-text-secondary mt-1">Stay updated with your orders and offers</p>
        </div>
        {unreadCount > 0 && (
          <button
            onClick={handleMarkAllAsRead}
            className="btn-primary"
          >
            Mark All as Read
          </button>
        )}
      </div>

      {/* Filters */}
      <div className="card p-4 mb-6">
        <div className="flex space-x-4">
          <button
            onClick={() => setFilter('all')}
            className={`px-4 py-2 rounded-lg font-medium ${
              filter === 'all' ? 'bg-primary-600 text-white dark:bg-primary-500' : 'bg-secondary-100 dark:bg-secondary-800 text-text-secondary hover:bg-secondary-200 dark:hover:bg-secondary-700'
            }`}
          >
            All ({notifications.length})
          </button>
          <button
            onClick={() => setFilter('unread')}
            className={`px-4 py-2 rounded-lg font-medium ${
              filter === 'unread' ? 'bg-primary-600 text-white dark:bg-primary-500' : 'bg-secondary-100 dark:bg-secondary-800 text-text-secondary hover:bg-secondary-200 dark:hover:bg-secondary-700'
            }`}
          >
            Unread ({unreadCount})
          </button>
          <button
            onClick={() => setFilter('read')}
            className={`px-4 py-2 rounded-lg font-medium ${
              filter === 'read' ? 'bg-primary-600 text-white dark:bg-primary-500' : 'bg-secondary-100 dark:bg-secondary-800 text-text-secondary hover:bg-secondary-200 dark:hover:bg-secondary-700'
            }`}
          >
            Read ({notifications.length - unreadCount})
          </button>
        </div>
      </div>

      {/* Notifications List */}
      <div className="space-y-4">
        {loading ? (
          <div className="flex items-center justify-center py-16">
            <Loader2 className="h-8 w-8 animate-spin text-primary-600 dark:text-primary-400" />
          </div>
        ) : error ? (
          <div className="card p-12 text-center">
            <p className="text-error mb-4">{error}</p>
            <button onClick={loadNotifications} className="btn-primary">Retry</button>
          </div>
        ) : filteredNotifications.length === 0 ? (
          <div className="card p-12 text-center">
            <Bell className="h-16 w-16 text-secondary-300 dark:text-secondary-600 mx-auto mb-4" />
            <h3 className="text-lg font-medium text-text-primary mb-2">No notifications</h3>
            <p className="text-text-secondary">
              {filter === 'unread' ? 'No unread notifications' : 'No notifications found'}
            </p>
          </div>
        ) : (
          filteredNotifications.map((notification) => (
            <div
              key={notification.id}
              className={`card p-6 ${!notification.read ? 'border-l-4 border-l-primary-600 dark:border-l-primary-500' : ''}`}
            >
              <div className="flex items-start space-x-4">
                <div className="flex-shrink-0 mt-1">
                  {getNotificationIcon(notification.type)}
                </div>
                <div className="flex-1 min-w-0">
                  <div className="flex items-start justify-between">
                    <div>
                      <h3 className={`font-semibold ${!notification.read ? 'text-text-primary' : 'text-text-secondary'}`}>
                        {notification.title}
                      </h3>
                      <p className="text-sm text-text-secondary mt-1">
                        {notification.message}
                      </p>
                      <p className="text-xs text-text-secondary mt-2">
                        {formatRelativeTime(notification.createdAt)}
                      </p>
                    </div>
                    <div className="flex items-center space-x-2">
                      {!notification.read && (
                        <button
                          onClick={() => handleMarkAsRead(notification.id)}
                          className="p-2 text-text-secondary hover:text-primary-600 dark:hover:text-primary-400 transition-colors"
                          title="Mark as read"
                        >
                          <Check className="h-4 w-4" />
                        </button>
                      )}
                      {!notification.read && (
                        <div className="w-2 h-2 bg-primary-600 dark:bg-primary-500 rounded-full"></div>
                      )}
                    </div>
                  </div>
                </div>
              </div>
            </div>
          ))
        )}
      </div>

      {/* Notification Preferences */}
      {preferences && (
        <div className="card p-6 mt-8">
          <h2 className="text-xl font-bold text-text-primary mb-1 flex items-center">
            <Settings className="h-5 w-5 mr-2" />
            Notification Preferences
          </h2>
          <p className="text-sm text-text-secondary mb-4">Choose how you want to be notified</p>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            {[
              { key: 'email', label: 'Email notifications' },
              { key: 'sms', label: 'SMS notifications' },
              { key: 'whatsapp', label: 'WhatsApp notifications' },
              { key: 'push', label: 'Push notifications' },
              { key: 'orderUpdates', label: 'Order updates' },
              { key: 'promotionalEmails', label: 'Promotional emails & offers' },
            ].map(({ key, label }) => (
              <label key={key} className="flex items-center justify-between p-3 rounded-lg bg-secondary-50 dark:bg-secondary-800">
                <span className="text-sm font-medium text-text-primary">{label}</span>
                <input
                  type="checkbox"
                  checked={!!preferences[key]}
                  onChange={(e) => handlePrefChange(key, e.target.checked)}
                  disabled={savingPrefs}
                  className="h-4 w-4 text-primary-600 rounded"
                />
              </label>
            ))}
          </div>
        </div>
      )}
    </div>
  )
}

export default CustomerNotifications
