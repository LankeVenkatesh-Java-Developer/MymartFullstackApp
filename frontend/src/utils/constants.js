export const ORDER_STATUSES = {
  CREATED: 'CREATED',
  PAYMENT_PENDING: 'PAYMENT_PENDING',
  CONFIRMED: 'CONFIRMED',
  PROCESSING: 'PROCESSING',
  SHIPPED: 'SHIPPED',
  OUT_FOR_DELIVERY: 'OUT_FOR_DELIVERY',
  DELIVERED: 'DELIVERED',
  CANCELLED: 'CANCELLED',
  PAYMENT_FAILED: 'PAYMENT_FAILED',
  REFUNDED: 'REFUNDED',
}

export const ORDER_STATUS_LABELS = {
  CREATED: 'Order Created',
  PAYMENT_PENDING: 'Payment Pending',
  CONFIRMED: 'Order Confirmed',
  PROCESSING: 'Processing',
  SHIPPED: 'Shipped',
  OUT_FOR_DELIVERY: 'Out for Delivery',
  DELIVERED: 'Delivered',
  CANCELLED: 'Cancelled',
  PAYMENT_FAILED: 'Payment Failed',
  REFUNDED: 'Refunded',
}

export const PAYMENT_METHODS = {
  UPI: 'UPI',
  CREDIT_CARD: 'Credit Card',
  DEBIT_CARD: 'Debit Card',
  NET_BANKING: 'Net Banking',
  WALLET: 'Wallet',
  CASH_ON_DELIVERY: 'Cash on Delivery',
}

export const ADDRESS_TYPES = {
  HOME: 'Home',
  OFFICE: 'Office',
  OTHER: 'Other',
}

export const USER_ROLES = {
  ADMIN: 'ADMIN',
  CUSTOMER: 'CUSTOMER',
}

export const SORT_OPTIONS = {
  POPULARITY: 'popularity',
  PRICE_LOW_HIGH: 'price_low_high',
  PRICE_HIGH_LOW: 'price_high_low',
  NEWEST: 'newest',
  RATING: 'rating',
}

export const PAGINATION = {
  DEFAULT_PAGE: 1,
  DEFAULT_LIMIT: 12,
  ADMIN_LIMIT: 10,
}

export const COUPON_CODES = {
  WELCOME10: 'WELCOME10',
  SAVE20: 'SAVE20',
  FLAT50: 'FLAT50',
}

export const SHIPPING_FEE = 50
export const FREE_SHIPPING_THRESHOLD = 500
export const TAX_RATE = 0.18
