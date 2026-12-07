const RAZORPAY_CHECKOUT_URL = 'https://checkout.razorpay.com/v1/checkout.js'

let scriptPromise = null

export const loadRazorpayScript = () => {
  if (window.Razorpay) return Promise.resolve(window.Razorpay)
  if (scriptPromise) return scriptPromise
  scriptPromise = new Promise((resolve, reject) => {
    const script = document.createElement('script')
    script.src = RAZORPAY_CHECKOUT_URL
    script.onload = () => resolve(window.Razorpay)
    script.onerror = () => {
      scriptPromise = null
      reject(new Error('Failed to load Razorpay checkout script'))
    }
    document.body.appendChild(script)
  })
  return scriptPromise
}

/**
 * Opens Razorpay Checkout.
 * @param {object} options - { keyId, orderId, amount (in currency units), currency, name, description, prefill, theme }
 * @returns {Promise<object>} resolves with { razorpay_payment_id, razorpay_order_id, razorpay_signature }
 */
export const openRazorpayCheckout = async (options) => {
  const Razorpay = await loadRazorpayScript()
  return new Promise((resolve, reject) => {
    const rzp = new Razorpay({
      key: options.keyId,
      order_id: options.orderId,
      amount: Math.round(options.amount * 100), // paise
      currency: options.currency || 'INR',
      name: options.name || 'MyMart',
      description: options.description || 'Order payment',
      prefill: options.prefill || {},
      theme: { color: '#4338CA' },
      modal: { ondismiss: () => reject(new Error('PAYMENT_DISMISSED')) },
      handler: (response) => resolve(response),
    })
    rzp.on('payment.failed', (response) => {
      reject(new Error(response?.error?.description || 'Payment failed'))
    })
    rzp.open()
  })
}
