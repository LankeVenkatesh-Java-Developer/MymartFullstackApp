import { forwardRef } from 'react'

const FormInput = forwardRef(({ label, error, icon: Icon, className = '', ...props }, ref) => {
  return (
    <div className={className}>
      {label && (
        <label className="block text-sm font-medium text-text-primary mb-1">
          {label}
        </label>
      )}
      <div className="relative">
        {Icon && (
          <Icon className="absolute left-3 top-1/2 transform -translate-y-1/2 h-5 w-5 text-text-secondary" />
        )}
        <input
          ref={ref}
          className={`w-full ${Icon ? 'pl-10' : 'pl-3'} pr-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary ${
            error ? 'border-error' : ''
          }`}
          {...props}
        />
      </div>
      {error && <p className="text-error text-sm mt-1">{error}</p>}
    </div>
  )
})

FormInput.displayName = 'FormInput'

export default FormInput
