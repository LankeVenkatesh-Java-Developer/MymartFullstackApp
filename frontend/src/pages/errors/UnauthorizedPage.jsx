import { Link } from 'react-router-dom'
import { Shield, Home, ArrowLeft } from 'lucide-react'

const UnauthorizedPage = () => {
  return (
    <div className="min-h-screen flex items-center justify-center bg-secondary-50 dark:bg-secondary-900">
      <div className="text-center px-4">
        <Shield className="h-24 w-24 text-error mx-auto mb-6" />
        <h1 className="text-3xl font-bold text-text-primary mb-4">Access Denied</h1>
        <p className="text-text-secondary mb-8 max-w-md mx-auto">
          You don't have permission to access this page. Please contact your administrator if you believe this is an error.
        </p>
        <div className="flex flex-col sm:flex-row gap-4 justify-center">
          <Link to="/" className="btn-primary flex items-center justify-center">
            <Home className="h-5 w-5 mr-2" />
            Go Home
          </Link>
          <button
            onClick={() => window.history.back()}
            className="btn-outline flex items-center justify-center"
          >
            <ArrowLeft className="h-5 w-5 mr-2" />
            Go Back
          </button>
        </div>
      </div>
    </div>
  )
}

export default UnauthorizedPage
