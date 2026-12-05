import { Outlet } from 'react-router-dom'

const AuthLayout = () => {
  return (
    <div className="min-h-screen bg-gradient-to-br from-primary-50 to-secondary-50 flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        <div className="text-center mb-8">
          <h1 className="text-3xl font-bold text-primary-700 mb-2">MyMart</h1>
          <p className="text-text-secondary">Your trusted online shopping destination</p>
        </div>
        <div className="bg-surface rounded-lg shadow-lg p-8">
          <Outlet />
        </div>
      </div>
    </div>
  )
}

export default AuthLayout
