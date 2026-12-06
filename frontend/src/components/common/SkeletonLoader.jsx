const SkeletonLoader = ({ className = '', variant = 'text' }) => {
  const variants = {
    text: 'h-4 bg-secondary-200 dark:bg-secondary-700 rounded',
    title: 'h-6 bg-secondary-200 dark:bg-secondary-700 rounded',
    card: 'h-48 bg-secondary-200 dark:bg-secondary-700 rounded-lg',
    avatar: 'w-10 h-10 bg-secondary-200 dark:bg-secondary-700 rounded-full',
    button: 'h-10 bg-secondary-200 dark:bg-secondary-700 rounded-lg',
    input: 'h-10 bg-secondary-200 dark:bg-secondary-700 rounded-lg',
  }

  return (
    <div className={`animate-pulse ${variants[variant]} ${className}`} />
  )
}

export default SkeletonLoader
