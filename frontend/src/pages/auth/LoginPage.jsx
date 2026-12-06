import { useState } from 'react'
import { Link, useNavigate, useLocation } from 'react-router-dom'
import { useDispatch, useSelector } from 'react-redux'
import { useForm } from 'react-hook-form'
import { yupResolver } from '@hookform/resolvers/yup'
import { loginSchema } from '../../utils/validators'
import { loginStart, loginSuccess, loginFailure } from '../../store/slices/authSlice'
import { authService } from '../../services/api/authService'
import { mapUser, unwrap } from '../../utils/apiMappers'
import { Eye, EyeOff, Mail, Lock, ArrowLeft } from 'lucide-react'

const LoginPage = () => {
  const [showPassword, setShowPassword] = useState(false)
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const location = useLocation()
  const { loading, error } = useSelector(state => state.auth)

  const fromState = location.state?.from
  const rawRedirect = typeof fromState === 'string'
    ? fromState
    : fromState ? `${fromState.pathname || '/'}${fromState.search || ''}` : null
  const redirectTo = rawRedirect && !rawRedirect.startsWith('/auth') ? rawRedirect : '/'

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: yupResolver(loginSchema),
  })

  const onSubmit = async (data) => {
    dispatch(loginStart())
    try {
      const response = await authService.login({ email: data.email, password: data.password })
      const payload = unwrap(response) || response
      const token = payload.accessToken || payload.token
      dispatch(loginSuccess({
        user: mapUser(payload.user),
        token,
        refreshToken: payload.refreshToken,
      }))
      const role = payload.user?.role
      navigate(role === 'ADMIN' ? '/admin' : redirectTo)
    } catch (err) {
      dispatch(loginFailure(err.apiMessage || err.message || 'Login failed'))
    }
  }

  const handleBack = () => {
    if (location.key !== 'default') {
      navigate(-1)
    } else {
      navigate('/')
    }
  }

  return (
    <div>
      <button
        type="button"
        onClick={handleBack}
        className="flex items-center text-sm text-text-secondary hover:text-primary-600 dark:hover:text-primary-400 transition-colors mb-4 -ml-1 px-1 py-1"
      >
        <ArrowLeft className="h-4 w-4 mr-1" />
        Back to Home
      </button>
      <h2 className="text-2xl font-bold text-text-primary mb-6 text-center">Welcome Back</h2>
      
      {error && (
        <div className="bg-error/10 border border-error text-error px-4 py-3 rounded-lg mb-4 dark:bg-error/20">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <div>
          <label className="block text-sm font-medium text-text-primary mb-1">
            Email or Mobile
          </label>
          <div className="relative">
            <Mail className="absolute left-3 top-1/2 transform -translate-y-1/2 h-5 w-5 text-text-secondary" />
            <input
              type="text"
              {...register('email')}
              className="w-full pl-10 pr-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
              placeholder="Enter your email or mobile"
            />
          </div>
          {errors.email && (
            <p className="text-error text-sm mt-1">{errors.email.message}</p>
          )}
        </div>

        <div>
          <label className="block text-sm font-medium text-text-primary mb-1">
            Password
          </label>
          <div className="relative">
            <Lock className="absolute left-3 top-1/2 transform -translate-y-1/2 h-5 w-5 text-text-secondary" />
            <input
              type={showPassword ? 'text' : 'password'}
              {...register('password')}
              className="w-full pl-10 pr-12 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
              placeholder="Enter your password"
            />
            <button
              type="button"
              onClick={() => setShowPassword(!showPassword)}
              className="absolute right-3 top-1/2 transform -translate-y-1/2 text-text-secondary hover:text-text-primary"
            >
              {showPassword ? <EyeOff className="h-5 w-5" /> : <Eye className="h-5 w-5" />}
            </button>
          </div>
          {errors.password && (
            <p className="text-error text-sm mt-1">{errors.password.message}</p>
          )}
        </div>

        <div className="flex items-center justify-between">
          <label className="flex items-center">
            <input
              type="checkbox"
              {...register('rememberMe')}
              className="mr-2"
            />
            <span className="text-sm text-text-secondary">Remember me</span>
          </label>
          <Link to="/auth/forgot-password" className="text-sm text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300">
            Forgot password?
          </Link>
        </div>

        <button
          type="submit"
          disabled={loading}
          className="w-full btn-primary py-3 disabled:opacity-50 disabled:cursor-not-allowed"
        >
          {loading ? 'Logging in...' : 'Login'}
        </button>
      </form>

      <div className="mt-6 text-center">
        <p className="text-text-secondary">
          Don't have an account?{' '}
          <Link to="/auth/register" className="text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300 font-medium">
            Sign up
          </Link>
        </p>
      </div>

      {/* Demo Credentials */}
      <div className="mt-6 p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
        <p className="text-sm text-text-secondary mb-2 font-medium">Demo Credentials:</p>
        <p className="text-sm text-text-secondary">Customer: john.doe@example.com / password123</p>
        <p className="text-sm text-text-secondary">Admin: admin@mymart.com / password123</p>
      </div>
    </div>
  )
}

export default LoginPage
