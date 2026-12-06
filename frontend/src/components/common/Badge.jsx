const Badge = ({ children, variant = 'default', size = 'md', className = '' }) => {
  const variants = {
    default: 'bg-secondary-100 dark:bg-secondary-800 text-text-secondary',
    success: 'bg-accent-100 dark:bg-accent-900 text-accent-800 dark:text-accent-200',
    warning: 'bg-yellow-100 dark:bg-yellow-900 text-yellow-800 dark:text-yellow-200',
    error: 'bg-error/10 dark:bg-error/20 text-error',
    info: 'bg-primary-100 dark:bg-primary-900 text-primary-700 dark:text-primary-300',
    primary: 'bg-primary-600 dark:bg-primary-500 text-white',
  }

  const sizes = {
    sm: 'px-2 py-0.5 text-xs',
    md: 'px-2.5 py-0.5 text-xs',
    lg: 'px-3 py-1 text-sm',
  }

  return (
    <span className={`inline-flex items-center rounded-full font-medium ${variants[variant]} ${sizes[size]} ${className}`}>
      {children}
    </span>
  )
}

export default Badge
