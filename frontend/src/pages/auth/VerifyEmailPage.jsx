import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import api from '../../services/api/api'
import { CheckCircle2, XCircle, Loader2, Mail } from 'lucide-react'

const VerifyEmailPage = () => {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token')
  const [status, setStatus] = useState(token ? 'loading' : 'error')
  const [message, setMessage] = useState('')

  useEffect(() => {
    if (!token) {
      setMessage('No verification token provided.')
      return
    }
    api.get('/auth/verify-email', { params: { token } })
      .then(() => {
        setStatus('success')
        setMessage('Your email address has been verified successfully.')
      })
      .catch((err) => {
        setStatus('error')
        setMessage(err.apiMessage || err.response?.data?.message || 'Verification link is invalid or has expired.')
      })
  }, [token])

  return (
    <div className="min-h-[60vh] flex items-center justify-center px-4">
      <div className="card max-w-md w-full p-8 text-center">
        {status === 'loading' && (
          <>
            <Loader2 className="h-12 w-12 animate-spin text-primary-600 dark:text-primary-400 mx-auto mb-4" />
            <h1 className="text-xl font-bold text-text-primary mb-2">Verifying your email...</h1>
          </>
        )}
        {status === 'success' && (
          <>
            <CheckCircle2 className="h-12 w-12 text-accent-600 dark:text-accent-400 mx-auto mb-4" />
            <h1 className="text-xl font-bold text-text-primary mb-2">Email Verified</h1>
            <p className="text-text-secondary mb-6">{message}</p>
            <Link to="/" className="btn-primary inline-block">Continue Shopping</Link>
          </>
        )}
        {status === 'error' && (
          <>
            <XCircle className="h-12 w-12 text-error mx-auto mb-4" />
            <h1 className="text-xl font-bold text-text-primary mb-2">Verification Failed</h1>
            <p className="text-text-secondary mb-6">{message}</p>
            <div className="flex flex-col sm:flex-row gap-3 justify-center">
              <Link to="/auth/login" className="btn-primary">Go to Login</Link>
              <Link to="/" className="btn-outline">Back to Home</Link>
            </div>
          </>
        )}
        {status === 'loading' && (
          <p className="text-sm text-text-secondary flex items-center justify-center">
            <Mail className="h-4 w-4 mr-2" /> Please wait while we confirm your email address.
          </p>
        )}
      </div>
    </div>
  )
}

export default VerifyEmailPage
