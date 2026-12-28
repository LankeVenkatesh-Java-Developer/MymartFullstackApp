import { useState, useEffect } from 'react'
import { Bell, X, Check, Package, Truck, XCircle, Tag } from 'lucide-react'
import { notificationService } from '../../services/api/notificationService'
import { mapNotification, unwrap } from '../../utils/apiMappers'
import { formatRelativeTime } from '../../utils/formatters'
import { toast } from 'react-toastify'

const NotificationDropdown = () => {
  const [isOpen, setIsOpen] = useState(false)
  const [notifications, setNotifications] = useState([])
  const [unreadCount, setUnreadCount] = useState(0)

  const loadNotifications = async () => {
    try {
      const res = await notificationService.getNotifications({ page: 1, limit: 10 })
      const data = unwrap(res)
      const list = (data?.content || data?.notifications || data || []).map(mapNotification)
      setNotifications(list)
      setUnreadCount(list.filter(n => !n.read).length)
    } catch {
      // silently ignore - dropdown is non-critical
    }
  }

  useEffect(() => {
    void Promise.resolve().then(loadNotifications)
  }, [])

  useEffect(() => {
    if (isOpen) {
      void Promise.resolve().then(loadNotifications)
    }
  }, [isOpen])

  useEffect(() => {
    const handleClickOutside = (event) => {
      if (isOpen && !event.target.closest('.notification-dropdown')) {
        setIsOpen(false)
      }
    }

    document.addEventListener('mousedown', handleClickOutside)
    return () => document.removeEventListener('mousedown', handleClickOutside)
  }, [isOpen])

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
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to mark all as read')
    }
  }

  return (
    <div className="relative notification-dropdown">
      <button
        onClick={() => setIsOpen(!isOpen)}
        className="relative p-2 text-text-secondary hover:text-primary-600 dark:hover:text-primary-400 transition-colors"
      >
        <Bell className="h-6 w-6" />
        {unreadCount > 0 && (
          <span className="absolute -top-1 -right-1 bg-error text-white text-xs rounded-full h-5 w-5 flex items-center justify-center">
            {unreadCount}
          </span>
        )}
      </button>

      {isOpen && (
        <div className="absolute right-0 mt-2 w-80 bg-surface dark:bg-secondary-800 rounded-lg shadow-lg border border-secondary-200 dark:border-secondary-700 z-50">
          {/* Header */}
          <div className="flex items-center justify-between p-4 border-b border-secondary-200 dark:border-secondary-700">
            <h3 className="font-semibold text-text-primary">Notifications</h3>
            <div className="flex items-center space-x-2">
              {unreadCount > 0 && (
                <button
                  onClick={handleMarkAllAsRead}
                  className="text-sm text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300"
                >
                  Mark all as read
                </button>
              )}
              <button
                onClick={() => setIsOpen(false)}
                className="p-1 text-text-secondary hover:text-text-primary"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          </div>

          {/* Notifications List */}
          <div className="max-h-96 overflow-y-auto">
            {notifications.length === 0 ? (
              <div className="p-8 text-center text-text-secondary">
                <Bell className="h-12 w-12 mx-auto mb-2 text-secondary-300 dark:text-secondary-600" />
                <p>No notifications yet</p>
              </div>
            ) : (
              notifications.map((notification) => (
                <div
                  key={notification.id}
                  className={`p-4 border-b border-secondary-100 dark:border-secondary-700 hover:bg-secondary-50 dark:hover:bg-secondary-800 cursor-pointer transition-colors ${
                    !notification.read ? 'bg-primary-50 dark:bg-primary-900/20' : ''
                  }`}
                  onClick={() => handleMarkAsRead(notification.id)}
                >
                  <div className="flex items-start space-x-3">
                    <div className="flex-shrink-0 mt-1">
                      {getNotificationIcon(notification.type)}
                    </div>
                    <div className="flex-1 min-w-0">
                      <p className={`text-sm ${!notification.read ? 'font-semibold text-text-primary' : 'text-text-secondary'}`}>
                        {notification.title}
                      </p>
                      <p className="text-sm text-text-secondary mt-1">
                        {notification.message}
                      </p>
                      <p className="text-xs text-text-secondary mt-2">
                        {formatRelativeTime(notification.createdAt)}
                      </p>
                    </div>
                    {!notification.read && (
                      <div className="flex-shrink-0">
                        <div className="w-2 h-2 bg-primary-600 dark:bg-primary-500 rounded-full"></div>
                      </div>
                    )}
                  </div>
                </div>
              ))
            )}
          </div>

          {/* Footer */}
          {notifications.length > 0 && (
            <div className="p-3 border-t border-secondary-200 dark:border-secondary-700 text-center">
              <button className="text-sm text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300 font-medium">
                View all notifications
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  )
}

export default NotificationDropdown
