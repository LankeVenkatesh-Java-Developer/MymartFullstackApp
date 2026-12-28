import { Routes, Route } from 'react-router-dom'
import CustomerLayout from '../layouts/CustomerLayout'
import AdminLayout from '../layouts/AdminLayout'
import AuthLayout from '../layouts/AuthLayout'
import ProtectedRoute from './ProtectedRoute'
import RoleBasedRoute from './RoleBasedRoute'

// Customer Pages
import HomePage from '../pages/customer/HomePage'
import ProductListingPage from '../pages/customer/ProductListingPage'
import ProductDetailsPage from '../pages/customer/ProductDetailsPage'
import CartPage from '../pages/customer/CartPage'
import CheckoutPage from '../pages/customer/CheckoutPage'
import MyOrdersPage from '../pages/customer/MyOrdersPage'
import OrderDetailsPage from '../pages/customer/OrderDetailsPage'
import ProfilePage from '../pages/customer/ProfilePage'
import AddressPage from '../pages/customer/AddressPage'
import CustomerNotifications from '../pages/customer/CustomerNotifications'
import WishlistPage from '../pages/customer/WishlistPage'

// Admin Pages
import AdminDashboard from '../pages/admin/AdminDashboard'
import CategoryManagement from '../pages/admin/CategoryManagement'
import ProductManagement from '../pages/admin/ProductManagement'
import ProductForm from '../pages/admin/ProductForm'
import OrderManagement from '../pages/admin/OrderManagement'
import CustomerManagement from '../pages/admin/CustomerManagement'
import ReportsPage from '../pages/admin/ReportsPage'
import AdminNotifications from '../pages/admin/AdminNotifications'
import AdminSettings from '../pages/admin/AdminSettings'
import EmailSettingsPage from '../pages/admin/EmailSettingsPage'
import PaymentGatewaySettingsPage from '../pages/admin/PaymentGatewaySettingsPage'
import PaymentManagementPage from '../pages/admin/PaymentManagementPage'
import InventoryManagement from '../pages/admin/InventoryManagement'
import CouponManagement from '../pages/admin/CouponManagement'
import BannerManagement from '../pages/admin/BannerManagement'
import AnnouncementManagement from '../pages/admin/AnnouncementManagement'

// Auth Pages
import LoginPage from '../pages/auth/LoginPage'
import RegisterPage from '../pages/auth/RegisterPage'
import ForgotPasswordPage from '../pages/auth/ForgotPasswordPage'
import ResetPasswordPage from '../pages/auth/ResetPasswordPage'
import VerifyEmailPage from '../pages/auth/VerifyEmailPage'

// Error Pages
import NotFoundPage from '../pages/errors/NotFoundPage'
import UnauthorizedPage from '../pages/errors/UnauthorizedPage'

const AppRoutes = () => {
  return (
    <Routes>
      {/* Auth Routes */}
      <Route path="/auth" element={<AuthLayout />}>
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
        <Route path="forgot-password" element={<ForgotPasswordPage />} />
        <Route path="reset-password" element={<ResetPasswordPage />} />
        <Route path="verify-email" element={<VerifyEmailPage />} />
      </Route>

      {/* Customer Routes */}
      <Route path="/" element={<CustomerLayout />}>
        <Route index element={<HomePage />} />
        <Route path="products" element={<ProductListingPage />} />
        <Route path="products/:id" element={<ProductDetailsPage />} />
        <Route path="products/category/:categoryId" element={<ProductListingPage />} />
        <Route path="cart" element={<CartPage />} />
        
        {/* Protected Customer Routes */}
        <Route path="checkout" element={
          <ProtectedRoute>
            <CheckoutPage />
          </ProtectedRoute>
        } />
        <Route path="orders" element={
          <ProtectedRoute>
            <MyOrdersPage />
          </ProtectedRoute>
        } />
        <Route path="orders/:id" element={
          <ProtectedRoute>
            <OrderDetailsPage />
          </ProtectedRoute>
        } />
        <Route path="profile" element={
          <ProtectedRoute>
            <ProfilePage />
          </ProtectedRoute>
        } />
        <Route path="addresses" element={
          <ProtectedRoute>
            <AddressPage />
          </ProtectedRoute>
        } />
        <Route path="wishlist" element={
          <ProtectedRoute>
            <WishlistPage />
          </ProtectedRoute>
        } />
        <Route path="notifications" element={
          <ProtectedRoute>
            <CustomerNotifications />
          </ProtectedRoute>
        } />
      </Route>

      {/* Admin Routes */}
      <Route path="/admin" element={
        <ProtectedRoute>
          <RoleBasedRoute allowedRoles={['ADMIN']}>
            <AdminLayout />
          </RoleBasedRoute>
        </ProtectedRoute>
      }>
        <Route index element={<AdminDashboard />} />
        <Route path="categories" element={<CategoryManagement />} />
        <Route path="products" element={<ProductManagement />} />
        <Route path="products/new" element={<ProductForm />} />
        <Route path="products/:id/edit" element={<ProductForm />} />
        <Route path="orders" element={<OrderManagement />} />
        <Route path="customers" element={<CustomerManagement />} />
        <Route path="reports" element={<ReportsPage />} />
        <Route path="notifications" element={<AdminNotifications />} />
        <Route path="settings" element={<AdminSettings />} />
        <Route path="email" element={<EmailSettingsPage />} />
        <Route path="payment-gateway" element={<PaymentGatewaySettingsPage />} />
        <Route path="payments" element={<PaymentManagementPage />} />
        <Route path="inventory" element={<InventoryManagement />} />
        <Route path="coupons" element={<CouponManagement />} />
        <Route path="banners" element={<BannerManagement />} />
        <Route path="announcements" element={<AnnouncementManagement />} />
      </Route>

      {/* Error Routes */}
      <Route path="/unauthorized" element={<UnauthorizedPage />} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}

export default AppRoutes
