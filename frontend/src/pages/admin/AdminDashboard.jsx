import { useState, useEffect } from 'react'
import { useSelector } from 'react-redux'
import { adminService } from '../../services/api/adminService'
import { formatCurrency } from '../../utils/formatters'
import { TrendingUp, ShoppingCart, Users, Package, AlertTriangle, DollarSign, Loader2 } from 'lucide-react'
import { LineChart, Line, BarChart, Bar, PieChart, Pie, Cell, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts'

const AdminDashboard = () => {
  const { user } = useSelector(state => state.auth)
  const [stats, setStats] = useState(null)
  const [revenueData, setRevenueData] = useState([])
  const [ordersData, setOrdersData] = useState([])
  const [categoryData, setCategoryData] = useState([])
  const [topProducts, setTopProducts] = useState([])
  const [recentOrders, setRecentOrders] = useState([])
  const [recentCustomers, setRecentCustomers] = useState([])
  const [lowStockProducts, setLowStockProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    const fetchDashboardData = async () => {
      try {
        setLoading(true)
        setError(null)

        // Fetch all dashboard data in parallel
        const [
          statsResponse,
          revenueResponse,
          ordersResponse,
          categoryResponse,
          topProductsResponse,
          recentOrdersResponse,
          recentCustomersResponse,
          lowStockResponse,
        ] = await Promise.all([
          adminService.getDashboardStats(),
          adminService.getRevenueChart(),
          adminService.getOrdersChart(),
          adminService.getCategoryDistribution(),
          adminService.getTopSellingProducts(),
          adminService.getRecentOrders(),
          adminService.getRecentCustomers(),
          adminService.getLowStockProducts(),
        ])

        setStats(statsResponse.data)
        setRevenueData(revenueResponse.data?.data || [])
        setOrdersData(ordersResponse.data?.data || [])
        setCategoryData(categoryResponse.data?.data || [])
        setTopProducts(topProductsResponse.data?.products || [])
        setRecentOrders(recentOrdersResponse.data?.orders || [])
        setRecentCustomers(recentCustomersResponse.data?.customers || [])
        setLowStockProducts(lowStockResponse.data?.products || [])
      } catch (err) {
        setError(err.message || 'Failed to load dashboard data')
      } finally {
        setLoading(false)
      }
    }

    fetchDashboardData()
  }, [])

  const COLORS = ['#4338CA', '#059669', '#DC2626', '#F59E0B', '#8B5CF6', '#EC4899']

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <Loader2 className="h-8 w-8 animate-spin text-primary-600 dark:text-primary-400" />
      </div>
    )
  }

  if (error) {
    return (
      <div className="card p-6 text-center">
        <p className="text-error mb-4">{error}</p>
        <button onClick={() => window.location.reload()} className="btn-primary">
          Retry
        </button>
      </div>
    )
  }

  if (!stats) {
    return (
      <div className="card p-6 text-center">
        <p className="text-text-secondary">No dashboard data available</p>
      </div>
    )
  }

  return (
    <div>
      <div className="mb-8">
        <h1 className="text-3xl font-bold text-text-primary">Dashboard</h1>
        <p className="text-text-secondary mt-1">Welcome back, {user?.firstName}!</p>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-4 mb-8">
        <div className="card p-4">
          <div className="flex items-center justify-between">
            <div>
              <p className="text-sm text-text-secondary">Total Revenue</p>
              <p className="text-2xl font-bold text-text-primary">{formatCurrency(stats.totalRevenue || 0)}</p>
            </div>
            <DollarSign className="h-8 w-8 text-accent-600 dark:text-accent-400" />
          </div>
        </div>

        <div className="card p-4">
          <div className="flex items-center justify-between">
            <div>
              <p className="text-sm text-text-secondary">Total Orders</p>
              <p className="text-2xl font-bold text-text-primary">{stats.totalOrders || 0}</p>
            </div>
            <ShoppingCart className="h-8 w-8 text-primary-600 dark:text-primary-400" />
          </div>
        </div>

        <div className="card p-4">
          <div className="flex items-center justify-between">
            <div>
              <p className="text-sm text-text-secondary">Total Customers</p>
              <p className="text-2xl font-bold text-text-primary">{stats.totalCustomers || 0}</p>
            </div>
            <Users className="h-8 w-8 text-primary-600 dark:text-primary-400" />
          </div>
        </div>

        <div className="card p-4">
          <div className="flex items-center justify-between">
            <div>
              <p className="text-sm text-text-secondary">Total Products</p>
              <p className="text-2xl font-bold text-text-primary">{stats.totalProducts || 0}</p>
            </div>
            <Package className="h-8 w-8 text-primary-600 dark:text-primary-400" />
          </div>
        </div>

        <div className="card p-4">
          <div className="flex items-center justify-between">
            <div>
              <p className="text-sm text-text-secondary">Pending Orders</p>
              <p className="text-2xl font-bold text-text-primary">{stats.pendingOrders || 0}</p>
            </div>
            <TrendingUp className="h-8 w-8 text-yellow-600 dark:text-yellow-400" />
          </div>
        </div>

        <div className="card p-4">
          <div className="flex items-center justify-between">
            <div>
              <p className="text-sm text-text-secondary">Low Stock</p>
              <p className="text-2xl font-bold text-text-primary">{stats.lowStockProducts || 0}</p>
            </div>
            <AlertTriangle className="h-8 w-8 text-error" />
          </div>
        </div>
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-8">
        {/* Revenue Chart */}
        <div className="card p-6">
          <h2 className="text-xl font-bold text-text-primary mb-4">Monthly Revenue</h2>
          <ResponsiveContainer width="100%" height={300}>
            <LineChart data={revenueData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
              <XAxis dataKey="period" stroke="#64748B" />
              <YAxis stroke="#64748B" />
              <Tooltip formatter={(value) => formatCurrency(value)} />
              <Legend />
              <Line type="monotone" dataKey="revenue" stroke="#4338CA" strokeWidth={2} />
            </LineChart>
          </ResponsiveContainer>
        </div>

        {/* Orders Chart */}
        <div className="card p-6">
          <h2 className="text-xl font-bold text-text-primary mb-4">Orders Overview</h2>
          <ResponsiveContainer width="100%" height={300}>
            <BarChart data={ordersData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
              <XAxis dataKey="period" stroke="#64748B" />
              <YAxis stroke="#64748B" />
              <Tooltip />
              <Legend />
              <Bar dataKey="orders" fill="#059669" />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-8">
        {/* Category Distribution */}
        <div className="card p-6">
          <h2 className="text-xl font-bold text-text-primary mb-4">Category Distribution</h2>
          <ResponsiveContainer width="100%" height={300}>
            <PieChart>
              <Pie
                data={categoryData}
                cx="50%"
                cy="50%"
                labelLine={false}
                label={({ name, percent }) => `${name} ${(percent * 100).toFixed(0)}%`}
                outerRadius={80}
                fill="#8884d8"
                dataKey="value"
              >
                {categoryData.map((entry, index) => (
                  <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} />
                ))}
              </Pie>
              <Tooltip />
            </PieChart>
          </ResponsiveContainer>
        </div>

        {/* Top Selling Products */}
        <div className="card p-6">
          <h2 className="text-xl font-bold text-text-primary mb-4">Top Selling Products</h2>
          <div className="space-y-3">
            {topProducts.length === 0 ? (
              <p className="text-text-secondary text-center py-8">No products found</p>
            ) : (
              topProducts.map((product, index) => (
                <div key={product.id} className="flex items-center justify-between">
                  <div className="flex items-center space-x-3">
                    <span className="w-8 h-8 bg-primary-100 text-primary-700 rounded-full flex items-center justify-center font-bold text-sm dark:bg-primary-900 dark:text-primary-300">
                      {index + 1}
                    </span>
                    <div>
                      <p className="font-medium text-text-primary">{product.name}</p>
                      <p className="text-sm text-text-secondary">{product.category?.name || product.brand}</p>
                    </div>
                  </div>
                  <div className="text-right">
                    <p className="font-bold text-text-primary">{formatCurrency(product.price)}</p>
                    <p className="text-sm text-text-secondary">{product.soldCount || product.reviewCount || 0} sold</p>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      </div>

      {/* Recent Activity */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Recent Orders */}
        <div className="card p-6">
          <h2 className="text-xl font-bold text-text-primary mb-4">Recent Orders</h2>
          <div className="space-y-3">
            {recentOrders.length === 0 ? (
              <p className="text-text-secondary text-center py-8">No orders found</p>
            ) : (
              recentOrders.map((order) => (
                <div key={order.id} className="flex items-center justify-between py-2 border-b border-secondary-100 dark:border-secondary-700 last:border-0">
                  <div>
                    <p className="font-medium text-text-primary">{order.orderNumber}</p>
                    <p className="text-sm text-text-secondary">{order.items?.length || 0} items</p>
                  </div>
                  <div className="text-right">
                    <p className="font-bold text-text-primary">{formatCurrency(order.total)}</p>
                    <p className="text-sm text-text-secondary">{order.status}</p>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>

        {/* Recent Customers */}
        <div className="card p-6">
          <h2 className="text-xl font-bold text-text-primary mb-4">Recent Customers</h2>
          <div className="space-y-3">
            {recentCustomers.length === 0 ? (
              <p className="text-text-secondary text-center py-8">No customers found</p>
            ) : (
              recentCustomers.map((customer) => (
                <div key={customer.id} className="flex items-center space-x-3 py-2 border-b border-secondary-100 dark:border-secondary-700 last:border-0">
                  <div className="w-10 h-10 bg-primary-600 rounded-full flex items-center justify-center dark:bg-primary-500">
                    <span className="text-white font-semibold">
                      {customer.firstName?.[0]}{customer.lastName?.[0]}
                    </span>
                  </div>
                  <div>
                    <p className="font-medium text-text-primary">{customer.firstName} {customer.lastName}</p>
                    <p className="text-sm text-text-secondary">{customer.email}</p>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>

        {/* Low Stock Alerts */}
        <div className="card p-6">
          <h2 className="text-xl font-bold text-text-primary mb-4">Low Stock Alerts</h2>
          <div className="space-y-3">
            {lowStockProducts.length === 0 ? (
              <p className="text-text-secondary text-center py-8">No low stock products</p>
            ) : (
              lowStockProducts.map((product) => (
                <div key={product.id} className="flex items-center justify-between py-2 border-b border-secondary-100 dark:border-secondary-700 last:border-0">
                  <div>
                    <p className="font-medium text-text-primary">{product.name}</p>
                    <p className="text-sm text-text-secondary">{product.brand}</p>
                  </div>
                  <span className="px-2 py-1 bg-error/10 text-error text-sm font-medium rounded dark:bg-error/20">
                    {product.stockQuantity} left
                  </span>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  )
}

export default AdminDashboard
