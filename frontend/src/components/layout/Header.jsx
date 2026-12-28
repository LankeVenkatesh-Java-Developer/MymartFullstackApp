import { useState, useEffect } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useSelector, useDispatch } from 'react-redux'
import { ShoppingCart, User, Menu, X, Heart } from 'lucide-react'
import { logout } from '../../store/slices/authSlice'
import { fetchCart } from '../../store/slices/cartSlice'
import SearchBar from '../common/SearchBar'
import NotificationDropdown from '../common/NotificationDropdown'
import ThemeToggle from '../common/ThemeToggle'

const Header = () => {
  const [isMobileMenuOpen, setIsMobileMenuOpen] = useState(false)
  const [isUserMenuOpen, setIsUserMenuOpen] = useState(false)
  const [scrolled, setScrolled] = useState(false)
  const { isAuthenticated, user } = useSelector(state => state.auth)
  const { cart } = useSelector(state => state.cart)
  const dispatch = useDispatch()
  const navigate = useNavigate()

  const cartCount = cart.items.reduce((total, item) => total + item.quantity, 0)

  useEffect(() => {
    if (isAuthenticated) {
      dispatch(fetchCart())
    }
  }, [isAuthenticated, dispatch])

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 8)
    onScroll()
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [])

  const handleLogout = () => {
    dispatch(logout())
    navigate('/')
  }

  return (
    <header className={`glass-header sticky top-0 z-50 border-b transition-shadow duration-300 ${scrolled ? 'border-secondary-200 dark:border-secondary-700 shadow-md' : 'border-transparent'}`}>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-16">
          {/* Logo */}
          <Link to="/" className="flex items-center">
            <span className="text-2xl font-bold text-primary-600 dark:text-primary-400">MyMart</span>
          </Link>

          {/* Search Bar - Desktop */}
          <div className="hidden md:block flex-1 max-w-2xl mx-8">
            <SearchBar />
          </div>

          {/* Right Side Actions */}
          <div className="flex items-center space-x-4">
            {/* Theme Toggle */}
            <ThemeToggle />

            {/* Notifications */}
            {isAuthenticated && (
              <NotificationDropdown />
            )}

            {/* Wishlist */}
            {isAuthenticated && (
              <Link to="/wishlist" className="relative p-2 text-text-secondary hover:text-red-500 transition-colors">
                <Heart className="h-6 w-6" />
              </Link>
            )}

            {/* Cart */}
            <Link to="/cart" className="relative p-2 text-text-secondary hover:text-primary-600 dark:hover:text-primary-400 transition-colors">
              <ShoppingCart className="h-6 w-6" />
              {cartCount > 0 && (
                <span className="absolute -top-1 -right-1 bg-accent-600 text-white text-xs rounded-full h-5 w-5 flex items-center justify-center dark:bg-accent-500">
                  {cartCount > 99 ? '99+' : cartCount}
                </span>
              )}
            </Link>

            {/* User Menu */}
            {isAuthenticated ? (
              <div className="relative">
                <button
                  onClick={() => setIsUserMenuOpen(!isUserMenuOpen)}
                  className="flex items-center space-x-2 p-2 text-text-secondary hover:text-primary-600 dark:hover:text-primary-400 transition-colors"
                >
                  <User className="h-6 w-6" />
                  <span className="hidden md:block text-sm font-medium text-text-primary">
                    {user?.firstName}
                  </span>
                </button>

                {isUserMenuOpen && (
                  <div className="absolute right-0 mt-2 w-48 bg-surface rounded-lg shadow-lg border border-secondary-200 dark:border-secondary-700 py-2">
                    <Link
                      to="/profile"
                      className="block px-4 py-2 text-sm text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800"
                      onClick={() => setIsUserMenuOpen(false)}
                    >
                      My Profile
                    </Link>
                    <Link
                      to="/orders"
                      className="block px-4 py-2 text-sm text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800"
                      onClick={() => setIsUserMenuOpen(false)}
                    >
                      My Orders
                    </Link>
                    <Link
                      to="/addresses"
                      className="block px-4 py-2 text-sm text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800"
                      onClick={() => setIsUserMenuOpen(false)}
                    >
                      My Addresses
                    </Link>
                    <Link
                      to="/wishlist"
                      className="block px-4 py-2 text-sm text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800"
                      onClick={() => setIsUserMenuOpen(false)}
                    >
                      My Wishlist
                    </Link>
                    {user?.role === 'ADMIN' && (
                      <Link
                        to="/admin"
                        className="block px-4 py-2 text-sm text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800"
                        onClick={() => setIsUserMenuOpen(false)}
                      >
                        Admin Dashboard
                      </Link>
                    )}
                    <hr className="my-2 border-secondary-200 dark:border-secondary-700" />
                    <button
                      onClick={handleLogout}
                      className="w-full text-left px-4 py-2 text-sm text-error hover:bg-secondary-50 dark:hover:bg-secondary-800"
                    >
                      Logout
                    </button>
                  </div>
                )}
              </div>
            ) : (
              <div className="flex items-center space-x-2">
                <Link
                  to="/auth/login"
                  className="btn-outline text-sm"
                >
                  Login
                </Link>
                <Link
                  to="/auth/register"
                  className="btn-primary text-sm"
                >
                  Register
                </Link>
              </div>
            )}

            {/* Mobile Menu Button */}
            <button
              onClick={() => setIsMobileMenuOpen(!isMobileMenuOpen)}
              className="md:hidden p-2 text-text-secondary hover:text-primary-600 dark:hover:text-primary-400"
            >
              {isMobileMenuOpen ? <X className="h-6 w-6" /> : <Menu className="h-6 w-6" />}
            </button>
          </div>
        </div>

        {/* Mobile Search Bar */}
        <div className="md:hidden pb-4">
          <SearchBar />
        </div>

        {/* Mobile Menu */}
        {isMobileMenuOpen && (
          <div className="md:hidden border-t border-secondary-200 dark:border-secondary-700 py-4">
            <nav className="flex flex-col space-y-2">
              <Link
                to="/"
                className="px-4 py-2 text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800 rounded-lg"
                onClick={() => setIsMobileMenuOpen(false)}
              >
                Home
              </Link>
              <Link
                to="/products"
                className="px-4 py-2 text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800 rounded-lg"
                onClick={() => setIsMobileMenuOpen(false)}
              >
                Products
              </Link>
              <Link
                to="/products?offers=true"
                className="px-4 py-2 text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800 rounded-lg"
                onClick={() => setIsMobileMenuOpen(false)}
              >
                Special Offers
              </Link>
              {isAuthenticated && (
                <>
                  <Link
                    to="/orders"
                    className="px-4 py-2 text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800 rounded-lg"
                    onClick={() => setIsMobileMenuOpen(false)}
                  >
                    My Orders
                  </Link>
                  <Link
                    to="/profile"
                    className="px-4 py-2 text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800 rounded-lg"
                    onClick={() => setIsMobileMenuOpen(false)}
                  >
                    My Profile
                  </Link>
                  <Link
                    to="/addresses"
                    className="px-4 py-2 text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800 rounded-lg"
                    onClick={() => setIsMobileMenuOpen(false)}
                  >
                    My Addresses
                  </Link>
                  <Link
                    to="/wishlist"
                    className="px-4 py-2 text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800 rounded-lg"
                    onClick={() => setIsMobileMenuOpen(false)}
                  >
                    My Wishlist
                  </Link>
                  {user?.role === 'ADMIN' && (
                    <Link
                      to="/admin"
                      className="px-4 py-2 text-text-primary hover:bg-secondary-50 dark:hover:bg-secondary-800 rounded-lg"
                      onClick={() => setIsMobileMenuOpen(false)}
                    >
                      Admin Dashboard
                    </Link>
                  )}
                </>
              )}
              {!isAuthenticated && (
                <div className="flex space-x-2 px-4 pt-2">
                  <Link
                    to="/auth/login"
                    className="flex-1 btn-outline text-center"
                    onClick={() => setIsMobileMenuOpen(false)}
                  >
                    Login
                  </Link>
                  <Link
                    to="/auth/register"
                    className="flex-1 btn-primary text-center"
                    onClick={() => setIsMobileMenuOpen(false)}
                  >
                    Register
                  </Link>
                </div>
              )}
            </nav>
          </div>
        )}
      </div>
    </header>
  )
}

export default Header
