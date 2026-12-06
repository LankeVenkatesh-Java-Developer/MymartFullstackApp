import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'

dayjs.extend(relativeTime)

export const formatCurrency = (amount) => {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 0,
    maximumFractionDigits: 0,
  }).format(amount)
}

export const formatDate = (date) => {
  return dayjs(date).format('DD MMM YYYY')
}

export const formatDateTime = (date) => {
  return dayjs(date).format('DD MMM YYYY, HH:mm')
}

export const formatRelativeTime = (date) => {
  return dayjs(date).fromNow()
}

export const formatPhoneNumber = (phone) => {
  if (!phone) return ''
  const cleaned = phone.replace(/\D/g, '')
  if (cleaned.length === 10) {
    return `+91 ${cleaned.slice(0, 5)} ${cleaned.slice(5)}`
  }
  return phone
}

export const calculateDiscount = (originalPrice, price) => {
  if (!originalPrice || !price) return 0
  return Math.round(((originalPrice - price) / originalPrice) * 100)
}

export const calculateTax = (amount, taxRate = 0.18) => {
  return Math.round(amount * taxRate)
}

export const calculateShipping = (subtotal, freeShippingThreshold = 500) => {
  if (subtotal >= freeShippingThreshold) return 0
  return 50
}

export const truncateText = (text, maxLength = 100) => {
  if (!text) return ''
  if (text.length <= maxLength) return text
  return text.substring(0, maxLength) + '...'
}

export const capitalizeFirstLetter = (string) => {
  if (!string) return ''
  return string.charAt(0).toUpperCase() + string.slice(1).toLowerCase()
}

export const formatOrderStatus = (status) => {
  return status
    .split('_')
    .map(word => word.charAt(0).toUpperCase() + word.slice(1).toLowerCase())
    .join(' ')
}

export const getOrderStatusColor = (status) => {
  const colors = {
    CREATED: 'bg-blue-100 dark:bg-blue-900 text-blue-800 dark:text-blue-200',
    PAYMENT_PENDING: 'bg-yellow-100 dark:bg-yellow-900 text-yellow-800 dark:text-yellow-200',
    CONFIRMED: 'bg-green-100 dark:bg-green-900 text-green-800 dark:text-green-200',
    PROCESSING: 'bg-purple-100 dark:bg-purple-900 text-purple-800 dark:text-purple-200',
    SHIPPED: 'bg-indigo-100 dark:bg-indigo-900 text-indigo-800 dark:text-indigo-200',
    OUT_FOR_DELIVERY: 'bg-cyan-100 dark:bg-cyan-900 text-cyan-800 dark:text-cyan-200',
    DELIVERED: 'bg-emerald-100 dark:bg-emerald-900 text-emerald-800 dark:text-emerald-200',
    CANCELLED: 'bg-red-100 dark:bg-red-900 text-red-800 dark:text-red-200',
    PAYMENT_FAILED: 'bg-red-100 dark:bg-red-900 text-red-800 dark:text-red-200',
    REFUNDED: 'bg-gray-100 dark:bg-gray-800 text-gray-800 dark:text-gray-200',
  }
  return colors[status] || 'bg-gray-100 dark:bg-gray-800 text-gray-800 dark:text-gray-200'
}

export const formatFileSize = (bytes) => {
  if (bytes === 0) return '0 Bytes'
  const k = 1024
  const sizes = ['Bytes', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

export const debounce = (func, wait) => {
  let timeout
  return function executedFunction(...args) {
    const later = () => {
      clearTimeout(timeout)
      func(...args)
    }
    clearTimeout(timeout)
    timeout = setTimeout(later, wait)
  }
}
