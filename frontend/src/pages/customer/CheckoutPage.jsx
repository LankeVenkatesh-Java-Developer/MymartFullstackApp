import { useState, useEffect } from 'react'
import { useNavigate, Link } from 'react-router-dom'
import { useSelector, useDispatch } from 'react-redux'
import { MapPin, Package, CreditCard, Check, ArrowLeft, ArrowRight, Truck, Loader2 } from 'lucide-react'
import { clearCartItems } from '../../store/slices/cartSlice'
import { cartService } from '../../services/api/cartService'
import { addressService } from '../../services/api/addressService'
import { orderService } from '../../services/api/orderService'
import { paymentService } from '../../services/api/paymentService'
import { mapCart, mapAddress, mapOrder, unwrap } from '../../utils/apiMappers'
import { formatCurrency } from '../../utils/formatters'
import PaymentMethodSelector from '../../components/common/PaymentMethodSelector'
import { openRazorpayCheckout } from '../../utils/razorpay'
import { toast } from 'react-toastify'

const CheckoutPage = () => {
  const navigate = useNavigate()
  const dispatch = useDispatch()
  const { user } = useSelector(state => state.auth)

  const [currentStep, setCurrentStep] = useState(1)
  const [cart, setCart] = useState({ items: [], subtotal: 0, discount: 0, shipping: 0, tax: 0, total: 0, couponCode: null })
  const [addresses, setAddresses] = useState([])
  const [selectedAddress, setSelectedAddress] = useState(null)
  const [paymentMethod, setPaymentMethod] = useState(null)
  const [gatewayConfig, setGatewayConfig] = useState(null)
  const [isProcessing, setIsProcessing] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  const steps = [
    { id: 1, name: 'Address', icon: MapPin },
    { id: 2, name: 'Review', icon: Package },
    { id: 3, name: 'Payment', icon: CreditCard },
    { id: 4, name: 'Confirm', icon: Check },
  ]

  useEffect(() => {
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const [cartRes, addrRes, gwRes] = await Promise.all([
          cartService.getCart(),
          addressService.getAddresses(),
          paymentService.getGatewayConfig().catch(() => null),
        ])
        const cartData = mapCart(unwrap(cartRes))
        setCart(cartData)
        if (cartData.items.length === 0) {
          navigate('/cart')
          return
        }
        if (gwRes) setGatewayConfig(unwrap(gwRes))
        const addrData = unwrap(addrRes)
        const list = (addrData?.addresses || addrData || []).map(mapAddress)
        setAddresses(list)
        const defaultAddr = list.find(a => a.isDefault) || list[0]
        if (defaultAddr) setSelectedAddress(defaultAddr)
      } catch (err) {
        setError(err.apiMessage || err.message || 'Failed to load checkout data')
      } finally {
        setLoading(false)
      }
    }
    load()
  }, [navigate])

  const items = cart.items
  const subtotal = cart.subtotal
  const discount = cart.discount
  const shipping = cart.shipping
  const tax = cart.tax
  const total = cart.total

  const handleNext = () => {
    if (currentStep < 4) setCurrentStep(currentStep + 1)
  }

  const handleBack = () => {
    if (currentStep > 1) setCurrentStep(currentStep - 1)
  }

  const handlePlaceOrder = async () => {
    setIsProcessing(true)
    try {
      const orderPayload = {
        items: items.map(item => ({
          productId: item.productId || item.product?.id,
          quantity: item.quantity,
        })),
        addressId: selectedAddress.id,
        paymentMethod,
        couponCode: cart.couponCode || undefined,
      }

      const orderRes = await orderService.createOrder(orderPayload)
      const order = mapOrder(unwrap(orderRes))

      const isCod = paymentMethod === 'COD' || paymentMethod === 'CASH_ON_DELIVERY'

      if (!isCod) {
        // Online payment via Razorpay checkout
        const payRes = await paymentService.initiatePayment({
          orderId: order.id,
          paymentMethod,
          gateway: 'RAZORPAY',
        })
        const pay = unwrap(payRes)

        if (gatewayConfig?.razorpayEnabled && pay.keyId && pay.gatewayOrderId) {
          try {
            const rzpResponse = await openRazorpayCheckout({
              keyId: pay.keyId,
              orderId: pay.gatewayOrderId,
              amount: order.total,
              currency: pay.currency || gatewayConfig.currency || 'INR',
              name: 'MyMart',
              description: `Order ${order.orderNumber || order.displayId}`,
              prefill: {
                email: user?.email,
                name: user ? `${user.firstName || ''} ${user.lastName || ''}`.trim() : undefined,
                contact: selectedAddress?.mobile,
              },
            })
            await paymentService.verifyPayment({
              paymentId: pay.paymentId,
              gatewayOrderId: rzpResponse.razorpay_order_id || pay.gatewayOrderId,
              gatewayPaymentId: rzpResponse.razorpay_payment_id,
              signature: rzpResponse.razorpay_signature,
              paymentMethod,
            })
            toast.success('Payment successful!')
          } catch (payErr) {
            if (payErr.message === 'PAYMENT_DISMISSED') {
              toast.info('Payment cancelled. You can complete payment later from your orders.')
            } else {
              toast.warning(payErr.apiMessage || 'Payment could not be completed. You can retry from your orders.')
            }
          }
        } else {
          // Sandbox/dev gateway fallback
          try {
            await paymentService.verifyPayment({
              paymentId: pay.paymentId,
              gatewayOrderId: pay.gatewayOrderId,
              gatewayPaymentId: `sandbox_pay_${pay.paymentId}`,
              signature: 'sandbox_success_signature',
              paymentMethod,
            })
          } catch (payErr) {
            toast.warning('Order placed but payment could not be completed. You can retry payment from your orders.')
          }
        }
      }

      try { await dispatch(clearCartItems()).unwrap() } catch { /* cart may already be cleared server-side */ }
      toast.success(`Order ${order.orderNumber || order.displayId} placed successfully`)
      navigate(`/orders/${order.id}`)
    } catch (err) {
      toast.error(err.apiMessage || 'Failed to place order')
    } finally {
      setIsProcessing(false)
    }
  }

  const canProceed = () => {
    switch (currentStep) {
      case 1:
        return selectedAddress !== null
      case 2:
        return true
      case 3:
        return paymentMethod !== null
      case 4:
        return true
      default:
        return false
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center py-24">
        <Loader2 className="h-10 w-10 animate-spin text-primary-600 dark:text-primary-400" />
      </div>
    )
  }

  if (error) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-16 text-center">
        <p className="text-error text-lg mb-4">{error}</p>
        <button onClick={() => navigate('/cart')} className="btn-primary">Back to Cart</button>
      </div>
    )
  }

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <h1 className="text-3xl font-bold text-text-primary mb-8">Checkout</h1>

      {/* Progress Steps */}
      <div className="mb-8">
        <div className="flex items-center justify-between">
          {steps.map((step, index) => {
            const Icon = step.icon
            const isActive = currentStep === step.id
            const isCompleted = currentStep > step.id

            return (
              <div key={step.id} className="flex items-center flex-1">
                <div className="flex flex-col items-center">
                  <div className={`
                    w-12 h-12 rounded-full flex items-center justify-center
                    ${isActive ? 'bg-primary-600 text-white dark:bg-primary-500' : isCompleted ? 'bg-accent-600 text-white dark:bg-accent-500' : 'bg-secondary-200 dark:bg-secondary-700 text-text-secondary'}`}>
                    {isCompleted ? <Check className="h-6 w-6" /> : <Icon className="h-6 w-6" />}
                  </div>
                  <span className={`mt-2 text-sm font-medium ${isActive ? 'text-primary-600 dark:text-primary-400' : 'text-text-secondary'}`}>
                    {step.name}
                  </span>
                </div>
                {index < steps.length - 1 && (
                  <div className={`flex-1 h-1 mx-4 ${isCompleted ? 'bg-accent-600 dark:bg-accent-500' : 'bg-secondary-200 dark:bg-secondary-700'}`} />
                )}
              </div>
            )
          })}
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Main Content */}
        <div className="lg:col-span-2">
          <div className="card p-6">
            {/* Step 1: Address Selection */}
            {currentStep === 1 && (
              <div>
                <h2 className="text-xl font-bold text-text-primary mb-4">Select Delivery Address</h2>
                {addresses.length === 0 ? (
                  <div className="text-center py-8">
                    <p className="text-text-secondary mb-4">You don't have any saved addresses.</p>
                    <Link to="/addresses" className="btn-primary">Add Address</Link>
                  </div>
                ) : (
                  <div className="space-y-4">
                    {addresses.map((address) => (
                      <label
                        key={address.id}
                        className={`block p-4 border-2 rounded-lg cursor-pointer transition-colors ${
                          selectedAddress?.id === address.id
                            ? 'border-primary-600 bg-primary-50 dark:border-primary-500 dark:bg-primary-900/20'
                            : 'border-secondary-200 dark:border-secondary-700 hover:border-secondary-300 dark:hover:border-secondary-600'
                        }`}
                      >
                        <div className="flex items-start">
                          <input
                            type="radio"
                            name="address"
                            checked={selectedAddress?.id === address.id}
                            onChange={() => setSelectedAddress(address)}
                            className="mt-1 mr-3"
                          />
                          <div className="flex-1">
                            <div className="flex items-center justify-between mb-2">
                              <h3 className="font-semibold text-text-primary">{address.fullName}</h3>
                              <span className="text-xs bg-secondary-100 dark:bg-secondary-800 text-text-secondary px-2 py-1 rounded">
                                {address.addressType}
                              </span>
                            </div>
                            <p className="text-sm text-text-secondary">{address.mobile}</p>
                            <p className="text-sm text-text-secondary mt-1">
                              {address.addressLine1}
                              {address.addressLine2 && `, ${address.addressLine2}`}
                            </p>
                            <p className="text-sm text-text-secondary">
                              {address.city}, {address.state} - {address.postalCode}
                            </p>
                            {address.isDefault && (
                              <span className="text-xs text-accent-600 dark:text-accent-400 font-medium mt-2 block">
                                Default Address
                              </span>
                            )}
                          </div>
                        </div>
                      </label>
                    ))}
                  </div>
                )}
                <Link
                  to="/addresses"
                  className="mt-4 btn-outline w-full inline-block text-center"
                >
                  + Add New Address
                </Link>
              </div>
            )}

            {/* Step 2: Review Items */}
            {currentStep === 2 && (
              <div>
                <h2 className="text-xl font-bold text-text-primary mb-4">Review Your Items</h2>
                <div className="space-y-4">
                  {items.map((item) => (
                    <div key={item.id} className="flex items-center space-x-4 p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
                      <img
                        src={item.product?.images?.[0] || 'https://via.placeholder.com/64'}
                        alt={item.product?.name || 'Product'}
                        className="w-16 h-16 object-cover rounded"
                      />
                      <div className="flex-1">
                        <h3 className="font-medium text-text-primary">{item.product?.name || 'Product'}</h3>
                        <p className="text-sm text-text-secondary">Quantity: {item.quantity}</p>
                      </div>
                      <span className="font-bold text-text-primary">
                        {formatCurrency(item.total ?? (item.price * item.quantity))}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* Step 3: Payment Method */}
            {currentStep === 3 && (
              <div>
                <h2 className="text-xl font-bold text-text-primary mb-4">Select Payment Method</h2>
                <PaymentMethodSelector
                  selectedMethod={paymentMethod}
                  onMethodChange={setPaymentMethod}
                  methods={gatewayConfig?.methods}
                />
              </div>
            )}

            {/* Step 4: Order Summary */}
            {currentStep === 4 && (
              <div>
                <h2 className="text-xl font-bold text-text-primary mb-4">Order Summary</h2>

                {/* Delivery Address */}
                <div className="mb-6 p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
                  <h3 className="font-semibold text-text-primary mb-2">Delivery Address</h3>
                  <p className="text-sm text-text-secondary">{selectedAddress?.fullName}</p>
                  <p className="text-sm text-text-secondary">{selectedAddress?.mobile}</p>
                  <p className="text-sm text-text-secondary">
                    {selectedAddress?.addressLine1}, {selectedAddress?.city}, {selectedAddress?.state}
                  </p>
                </div>

                {/* Payment Method */}
                <div className="mb-6 p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
                  <h3 className="font-semibold text-text-primary mb-2">Payment Method</h3>
                  <p className="text-sm text-text-secondary">
                    {(paymentMethod === 'CASH_ON_DELIVERY' || paymentMethod === 'COD')
                      ? 'Cash on Delivery'
                      : paymentMethod?.replace(/_/g, ' ')}
                  </p>
                </div>

                {/* Items */}
                <div className="mb-6">
                  <h3 className="font-semibold text-text-primary mb-2">Items ({items.length})</h3>
                  <div className="space-y-2">
                    {items.map((item) => (
                      <div key={item.id} className="flex justify-between text-sm">
                        <span className="text-text-secondary">
                          {item.product?.name || 'Product'} x {item.quantity}
                        </span>
                        <span className="font-medium text-text-primary">
                          {formatCurrency(item.total ?? (item.price * item.quantity))}
                        </span>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            )}

            {/* Navigation Buttons */}
            <div className="flex justify-between mt-8">
              <button
                onClick={handleBack}
                disabled={currentStep === 1}
                className="btn-outline flex items-center disabled:opacity-50 disabled:cursor-not-allowed"
              >
                <ArrowLeft className="h-4 w-4 mr-2" />
                Back
              </button>

              {currentStep < 4 ? (
                <button
                  onClick={handleNext}
                  disabled={!canProceed()}
                  className="btn-primary flex items-center disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  Next
                  <ArrowRight className="h-4 w-4 ml-2" />
                </button>
              ) : (
                <button
                  onClick={handlePlaceOrder}
                  disabled={isProcessing}
                  className="btn-accent flex items-center disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  {isProcessing ? <Loader2 className="h-4 w-4 mr-2 animate-spin" /> : null}
                  {isProcessing ? 'Processing...' : 'Place Order'}
                </button>
              )}
            </div>
          </div>
        </div>

        {/* Order Summary Sidebar */}
        <div className="lg:col-span-1">
          <div className="card p-6 sticky top-24">
            <h2 className="text-xl font-bold text-text-primary mb-4">Order Summary</h2>

            <div className="space-y-3 mb-6">
              <div className="flex justify-between">
                <span className="text-text-secondary">Subtotal</span>
                <span className="font-medium text-text-primary">{formatCurrency(subtotal)}</span>
              </div>
              {discount > 0 && (
                <div className="flex justify-between">
                  <span className="text-text-secondary">Discount</span>
                  <span className="font-medium text-accent-600 dark:text-accent-400">-{formatCurrency(discount)}</span>
                </div>
              )}
              <div className="flex justify-between">
                <span className="text-text-secondary">Shipping</span>
                <span className="font-medium text-text-primary">
                  {shipping === 0 ? 'FREE' : formatCurrency(shipping)}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-text-secondary">Tax (18% GST)</span>
                <span className="font-medium text-text-primary">{formatCurrency(tax)}</span>
              </div>
              <hr className="border-secondary-200 dark:border-secondary-700" />
              <div className="flex justify-between text-lg font-bold">
                <span className="text-text-primary">Total</span>
                <span className="text-primary-600 dark:text-primary-400">{formatCurrency(total)}</span>
              </div>
            </div>

            <div className="text-sm text-text-secondary space-y-2">
              <div className="flex items-center">
                <Truck className="h-4 w-4 mr-2" />
                <span>Free shipping on orders above ₹500</span>
              </div>
              <div className="flex items-center">
                <Check className="h-4 w-4 mr-2" />
                <span>7-day return policy</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}

export default CheckoutPage
