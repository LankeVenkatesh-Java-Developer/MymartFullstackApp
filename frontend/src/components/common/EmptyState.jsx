import { Link } from 'react-router-dom'

const EmptyState = ({ icon: Icon, title, message, actionText, actionLink, onAction }) => {
  return (
    <div className="text-center py-12">
      {Icon && <Icon className="h-24 w-24 text-secondary-300 dark:text-secondary-600 mx-auto mb-4" />}
      <h2 className="text-2xl font-bold text-text-primary mb-2">{title}</h2>
      <p className="text-text-secondary mb-6">{message}</p>
      {actionText && (
        actionLink ? (
          <Link to={actionLink} className="btn-primary">
            {actionText}
          </Link>
        ) : (
          <button onClick={onAction} className="btn-primary">
            {actionText}
          </button>
        )
      )}
    </div>
  )
}

export default EmptyState
