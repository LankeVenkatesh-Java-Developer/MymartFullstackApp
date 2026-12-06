import { useState, useEffect } from 'react'
import { useSelector, useDispatch } from 'react-redux'
import { updateUser } from '../../store/slices/authSlice'
import { authService } from '../../services/api/authService'
import { mapUser, unwrap } from '../../utils/apiMappers'
import { formatPhoneNumber, formatDate } from '../../utils/formatters'
import { User, Mail, Phone, MapPin, Package, Lock, Edit } from 'lucide-react'
import { toast } from 'react-toastify'

const ProfilePage = () => {
  const { user } = useSelector(state => state.auth)
  const dispatch = useDispatch()
  const [isEditing, setIsEditing] = useState(false)
  const [formData, setFormData] = useState({
    firstName: user?.firstName || '',
    lastName: user?.lastName || '',
    email: user?.email || '',
    mobile: user?.mobile || '',
  })

  const handleInputChange = (e) => {
    const { name, value } = e.target
    setFormData(prev => ({ ...prev, [name]: value }))
  }

  const handleSave = async () => {
    try {
      const res = await authService.updateProfile({
        firstName: formData.firstName,
        lastName: formData.lastName,
        email: formData.email,
        mobile: formData.mobile,
      })
      const updated = mapUser(unwrap(res))
      dispatch(updateUser(updated || formData))
      setIsEditing(false)
      toast.success('Profile updated successfully')
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to update profile')
    }
  }

  const handleCancel = () => {
    setFormData({
      firstName: user?.firstName || '',
      lastName: user?.lastName || '',
      email: user?.email || '',
      mobile: user?.mobile || '',
    })
    setIsEditing(false)
  }

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <h1 className="text-3xl font-bold text-text-primary mb-8">My Profile</h1>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Profile Card */}
        <div className="lg:col-span-1">
          <div className="card p-6 text-center">
            <div className="w-24 h-24 bg-primary-600 dark:bg-primary-500 rounded-full flex items-center justify-center mx-auto mb-4">
              <span className="text-3xl font-bold text-white">
                {user?.firstName?.[0]}{user?.lastName?.[0]}
              </span>
            </div>
            <h2 className="text-xl font-bold text-text-primary mb-1">
              {user?.firstName} {user?.lastName}
            </h2>
            <p className="text-text-secondary mb-4">{user?.email}</p>
            <span className="inline-block px-3 py-1 bg-primary-100 dark:bg-primary-900 text-primary-700 dark:text-primary-300 text-sm font-medium rounded-full">
              {user?.role}
            </span>
          </div>
        </div>

        {/* Profile Details */}
        <div className="lg:col-span-2 space-y-6">
          {/* Personal Information */}
          <div className="card p-6">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-xl font-bold text-text-primary flex items-center">
                <User className="h-5 w-5 mr-2" />
                Personal Information
              </h2>
              {!isEditing ? (
                <button
                  onClick={() => setIsEditing(true)}
                  className="btn-outline text-sm flex items-center"
                >
                  <Edit className="h-4 w-4 mr-1" />
                  Edit
                </button>
              ) : (
                <div className="flex space-x-2">
                  <button onClick={handleCancel} className="btn-outline text-sm">
                    Cancel
                  </button>
                  <button onClick={handleSave} className="btn-primary text-sm">
                    Save
                  </button>
                </div>
              )}
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label className="block text-sm font-medium text-text-primary mb-1">
                  First Name
                </label>
                {isEditing ? (
                  <input
                    type="text"
                    name="firstName"
                    value={formData.firstName}
                    onChange={handleInputChange}
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                ) : (
                  <p className="text-text-secondary">{user?.firstName}</p>
                )}
              </div>

              <div>
                <label className="block text-sm font-medium text-text-primary mb-1">
                  Last Name
                </label>
                {isEditing ? (
                  <input
                    type="text"
                    name="lastName"
                    value={formData.lastName}
                    onChange={handleInputChange}
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                ) : (
                  <p className="text-text-secondary">{user?.lastName}</p>
                )}
              </div>

              <div>
                <label className="block text-sm font-medium text-text-primary mb-1 flex items-center">
                  <Mail className="h-4 w-4 mr-1" />
                  Email
                </label>
                {isEditing ? (
                  <input
                    type="email"
                    name="email"
                    value={formData.email}
                    onChange={handleInputChange}
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                ) : (
                  <p className="text-text-secondary">{user?.email}</p>
                )}
              </div>

              <div>
                <label className="block text-sm font-medium text-text-primary mb-1 flex items-center">
                  <Phone className="h-4 w-4 mr-1" />
                  Mobile Number
                </label>
                {isEditing ? (
                  <input
                    type="tel"
                    name="mobile"
                    value={formData.mobile}
                    onChange={handleInputChange}
                    className="w-full px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
                  />
                ) : (
                  <p className="text-text-secondary">{formatPhoneNumber(user?.mobile)}</p>
                )}
              </div>
            </div>
          </div>

          {/* Account Information */}
          <div className="card p-6">
            <h2 className="text-xl font-bold text-text-primary mb-4 flex items-center">
              <Lock className="h-5 w-5 mr-2" />
              Account Information
            </h2>
            <div className="space-y-3">
              <div className="flex justify-between items-center py-2 border-b border-secondary-100 dark:border-secondary-700">
                <span className="text-text-secondary">Account Status</span>
                <span className="font-medium text-accent-600 dark:text-accent-400">{user?.status || 'Active'}</span>
              </div>
              <div className="flex justify-between items-center py-2 border-b border-secondary-100 dark:border-secondary-700">
                <span className="text-text-secondary">Member Since</span>
                <span className="font-medium text-text-primary">
                  {user?.createdAt ? formatDate(user.createdAt) : '—'}
                </span>
              </div>
            </div>
          </div>

          {/* Quick Links */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <a
              href="/orders"
              className="card p-4 flex items-center space-x-3 hover:shadow-md transition-shadow"
            >
              <Package className="h-8 w-8 text-primary-600 dark:text-primary-400" />
              <div>
                <h3 className="font-semibold text-text-primary">My Orders</h3>
                <p className="text-sm text-text-secondary">View your order history</p>
              </div>
            </a>
            <a
              href="/addresses"
              className="card p-4 flex items-center space-x-3 hover:shadow-md transition-shadow"
            >
              <MapPin className="h-8 w-8 text-accent-600 dark:text-accent-400" />
              <div>
                <h3 className="font-semibold text-text-primary">My Addresses</h3>
                <p className="text-sm text-text-secondary">Manage delivery addresses</p>
              </div>
            </a>
          </div>
        </div>
      </div>
    </div>
  )
}

export default ProfilePage
