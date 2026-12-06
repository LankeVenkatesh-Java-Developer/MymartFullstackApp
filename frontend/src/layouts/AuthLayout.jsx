import { Outlet } from 'react-router-dom'

const AuthLayout = () => {
  return (
    <div className="min-h-screen bg-gradient-to-br from-primary-50 to-secondary-50 dark:from-primary-900 dark:to-secondary-900 flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        <div className="text-center mb-8">
          <h1 className="text-3xl font-bold text-primary-700 dark:text-primary-400 mb-2">MyMart</h1>
          <p className="text-text-secondary">Your trusted online shopping destination</p>
        </div>
        <div className="bg-surface dark:bg-secondary-800 rounded-xl shadow-lg p-6 sm:p-8 border border-secondary-200 dark:border-secondary-700">
          <Outlet />
        </div>
      </div>
    </div>
  )
}

export default AuthLayout
