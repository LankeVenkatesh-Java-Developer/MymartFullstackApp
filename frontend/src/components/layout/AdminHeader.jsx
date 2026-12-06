import { useState, useEffect } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Bell, ChevronDown } from 'lucide-react'
import { useSelector, useDispatch } from 'react-redux'
import { logout } from '../../store/slices/authSlice'
import { notificationService } from '../../services/api/notificationService'
import { unwrap } from '../../utils/apiMappers'
import ThemeToggle from '../common/ThemeToggle'

const AdminHeader = () => {
  const [isProfileOpen, setIsProfileOpen] = useState(false)
  const [unreadCount, setUnreadCount] = useState(0)
  const { user } = useSelector(state => state.auth)
  const dispatch = useDispatch()
  const navigate = useNavigate()

  useEffect(() => {
    notificationService.getUnreadCount()
      .then(res => {
        const data = unwrap(res)
        setUnreadCount(Number(data?.count ?? data?.unreadCount ?? 0))
      })
      .catch(() => setUnreadCount(0))
  }, [])

  const handleLogout = () => {
    dispatch(logout())
    navigate('/')
  }

  return (
    <header className="bg-surface shadow-sm sticky top-0 z-30 border-b border-secondary-200 dark:border-secondary-700">
      <div className="flex items-center justify-between px-6 py-4">
        {/* Breadcrumbs */}
        <div className="flex items-center space-x-2 text-sm text-text-secondary">
          <span>Admin</span>
          <span>/</span>
          <span className="text-text-primary font-medium">Dashboard</span>
        </div>

        {/* Right Side Actions */}
        <div className="flex items-center space-x-4">
          {/* Theme Toggle */}
          <ThemeToggle />

          {/* Notifications */}
          <button className="relative p-2 text-text-secondary hover:text-primary-600 dark:hover:text-primary-400 transition-colors">
            <Bell className="h-6 w-6" />
            {unreadCount > 0 && (
              <span className="absolute -top-1 -right-1 bg-error text-white text-xs rounded-full h-5 w-5 flex items-center justify-center">
                {unreadCount}
              </span>
            )}
          </button>

          {/* Profile */}
          <div className="relative">
            <button
              onClick={() => setIsProfileOpen(!isProfileOpen)}
              className="flex items-center space-x-2 p-2 text-text-secondary hover:text-primary-600 dark:hover:text-primary-400 transition-colors"
            >
              <div className="w-8 h-8 bg-primary-600 rounded-full flex items-center justify-center dark:bg-primary-500">
                <span className="text-white text-sm font-semibold">
                  {user?.firstName?.[0]}{user?.lastName?.[0]}
                </span>
              </div>
              <span className="hidden md:block text-sm font-medium text-text-primary">
                {user?.firstName} {user?.lastName}
              </span>
              <ChevronDown className="h-4 w-4" />
            </button>

            {isProfileOpen && (
              <div className="absolute right-0 mt-2 w-48 bg-surface rounded-lg shadow-lg border border-secondary-200 dark:border-secondary-700 py-2">
                <Link
                  to="/admin/settings"
                  className="block px-4 py-2 text-sm text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800"
                  onClick={() => setIsProfileOpen(false)}
                >
                  Settings
                </Link>
                <Link
                  to="/profile"
                  className="block px-4 py-2 text-sm text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800"
                  onClick={() => setIsProfileOpen(false)}
                >
                  My Profile
                </Link>
                <hr className="my-2 border-secondary-200 dark:border-secondary-700" />
                <button
                  onClick={handleLogout}
                  className="w-full text-left px-4 py-2 text-sm text-error hover:bg-secondary-50 dark:hover:bg-secondary-800"
                >
                  Logout
                </button>
              </div>
            )}
          </div>
        </div>
      </div>
    </header>
  )
}

export default AdminHeader
