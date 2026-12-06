import { CreditCard, Smartphone, Building2, Wallet, Banknote, Check } from 'lucide-react'

const PaymentMethodSelector = ({ selectedMethod, onMethodChange }) => {
  const paymentMethods = [
    {
      id: 'UPI',
      name: 'UPI',
      description: 'Pay using UPI apps like GPay, PhonePe, Paytm',
      icon: Smartphone,
      popular: true,
    },
    {
      id: 'CREDIT_CARD',
      name: 'Credit Card',
      description: 'Visa, Mastercard, RuPay, Amex',
      icon: CreditCard,
    },
    {
      id: 'DEBIT_CARD',
      name: 'Debit Card',
      description: 'All major debit cards',
      icon: CreditCard,
    },
    {
      id: 'NET_BANKING',
      name: 'Net Banking',
      description: 'All major banks supported',
      icon: Building2,
    },
    {
      id: 'WALLET',
      name: 'Wallet',
      description: 'Paytm, PhonePe, Amazon Pay, etc.',
      icon: Wallet,
    },
    {
      id: 'CASH_ON_DELIVERY',
      name: 'Cash on Delivery',
      description: 'Pay when you receive your order',
      icon: Banknote,
    },
  ]

  return (
    <div className="space-y-3">
      {paymentMethods.map((method) => {
        const Icon = method.icon
        const isSelected = selectedMethod === method.id
        
        return (
          <label
            key={method.id}
            className={`block p-4 border-2 rounded-lg cursor-pointer transition-colors ${
              isSelected
                ? 'border-primary-600 bg-primary-50 dark:border-primary-500 dark:bg-primary-900/20'
                : 'border-secondary-200 dark:border-secondary-700 hover:border-secondary-300 dark:hover:border-secondary-600'
            }`}
          >
            <div className="flex items-center">
              <input
                type="radio"
                name="paymentMethod"
                value={method.id}
                checked={isSelected}
                onChange={() => onMethodChange(method.id)}
                className="mr-3"
              />
              <div className="flex-1">
                <div className="flex items-center justify-between">
                  <div className="flex items-center space-x-3">
                    <Icon className="h-6 w-6 text-text-secondary" />
                    <div>
                      <h3 className="font-semibold text-text-primary flex items-center">
                        {method.name}
                        {method.popular && (
                          <span className="ml-2 px-2 py-0.5 bg-accent-100 dark:bg-accent-900 text-accent-800 dark:text-accent-200 text-xs font-medium rounded">
                            Popular
                          </span>
                        )}
                      </h3>
                      <p className="text-sm text-text-secondary">{method.description}</p>
                    </div>
                  </div>
                  {isSelected && (
                    <Check className="h-5 w-5 text-primary-600 dark:text-primary-400" />
                  )}
                </div>
              </div>
            </div>
          </label>
        )
      })}
    </div>
  )
}

export default PaymentMethodSelector
