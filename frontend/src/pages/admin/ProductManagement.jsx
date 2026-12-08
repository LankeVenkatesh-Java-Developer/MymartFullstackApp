import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import { useSelector, useDispatch } from 'react-redux'
import { fetchProducts, deleteProduct, updateProduct } from '../../store/slices/productsSlice'
import { categoryService } from '../../services/api/categoryService'
import { unwrap } from '../../utils/apiMappers'
import { formatCurrency } from '../../utils/formatters'
import { Plus, Edit, Trash2, Search, Eye, EyeOff, Loader2, ChevronLeft, ChevronRight } from 'lucide-react'
import ConfirmDialog from '../../components/common/ConfirmDialog'
import { toast } from 'react-toastify'

const ProductManagement = () => {
  const dispatch = useDispatch()
  const { products, loading, error, pagination } = useSelector(state => state.products)
  const [categoryOptions, setCategoryOptions] = useState([])
  const [searchTerm, setSearchTerm] = useState('')
  const [categoryFilter, setCategoryFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [stockFilter, setStockFilter] = useState('')
  const [minPrice, setMinPrice] = useState('')
  const [maxPrice, setMaxPrice] = useState('')
  const [page, setPage] = useState(1)
  const [deleteConfirm, setDeleteConfirm] = useState({ isOpen: false, productId: null })

  useEffect(() => {
    categoryService.getCategoryOptions()
      .then(res => {
        const list = unwrap(res) || []
        const nameById = new Map(list.map(c => [c.id, c.name]))
        setCategoryOptions(list.map(c => ({
          ...c,
          parentName: c.parentId ? nameById.get(c.parentId) || '' : '',
        })))
      })
      .catch(() => setCategoryOptions([]))
  }, [])

  useEffect(() => {
    const params = {
      search: searchTerm || undefined,
      categoryId: categoryFilter || undefined,
      status: statusFilter || undefined,
      minPrice: minPrice || undefined,
      maxPrice: maxPrice || undefined,
      inStock: stockFilter === 'in_stock' ? true : stockFilter === 'out_of_stock' ? false : undefined,
      page,
      limit: 10,
    }
    dispatch(fetchProducts(params))
  }, [dispatch, searchTerm, categoryFilter, statusFilter, stockFilter, minPrice, maxPrice, page])

  const filteredProducts = products.filter(product => {
    if (stockFilter === 'low_stock') {
      const threshold = product.minStockLevel > 0 ? product.minStockLevel : 10
      return product.stockQuantity > 0 && product.stockQuantity <= threshold
    }
    return true
  })

  const handleDelete = (id) => {
    setDeleteConfirm({ isOpen: true, productId: id })
  }

  const confirmDelete = async () => {
    try {
      await dispatch(deleteProduct(deleteConfirm.productId)).unwrap()
      toast.success('Product deleted successfully')
    } catch (err) {
      toast.error(err.message || 'Failed to delete product')
    }
    setDeleteConfirm({ isOpen: false, productId: null })
  }

  const handleToggleStatus = async (product) => {
    try {
      await dispatch(updateProduct({
        id: product.id,
        productData: {
          ...product,
          status: product.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
        }
      })).unwrap()
      toast.success('Product status updated')
    } catch (err) {
      toast.error(err.message || 'Failed to update status')
    }
  }

  if (loading && products.length === 0) {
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
        <button onClick={() => dispatch(fetchProducts())} className="btn-primary">
          Retry
        </button>
      </div>
    )
  }

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-3xl font-bold text-text-primary">Product Management</h1>
          <p className="text-text-secondary mt-1">Manage your product catalog</p>
        </div>
        <Link to="/admin/products/new" className="btn-primary flex items-center">
          <Plus className="h-4 w-4 mr-2" />
          Add Product
        </Link>
      </div>

      {/* Filters */}
      <div className="card p-4 mb-6">
        <div className="grid grid-cols-1 md:grid-cols-3 xl:grid-cols-6 gap-4">
          <div className="relative">
            <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-5 w-5 text-text-secondary" />
            <input
              type="text"
              placeholder="Search name or SKU..."
              value={searchTerm}
              onChange={(e) => { setSearchTerm(e.target.value); setPage(1) }}
              className="w-full pl-10 pr-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
            />
          </div>
          <select
            value={categoryFilter}
            onChange={(e) => { setCategoryFilter(e.target.value); setPage(1) }}
            className="px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
          >
            <option value="">All Categories</option>
            {categoryOptions.map((category) => (
              <option key={category.id} value={category.id}>
                {category.parentName ? `${category.parentName} / ${category.name}` : category.name}
              </option>
            ))}
          </select>
          <select
            value={statusFilter}
            onChange={(e) => { setStatusFilter(e.target.value); setPage(1) }}
            className="px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
          >
            <option value="">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </select>
          <select
            value={stockFilter}
            onChange={(e) => { setStockFilter(e.target.value); setPage(1) }}
            className="px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
          >
            <option value="">All Stock Status</option>
            <option value="in_stock">In Stock</option>
            <option value="out_of_stock">Out of Stock</option>
            <option value="low_stock">Low Stock</option>
          </select>
          <input
            type="number"
            min="0"
            placeholder="Min price"
            value={minPrice}
            onChange={(e) => { setMinPrice(e.target.value); setPage(1) }}
            className="px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
          />
          <input
            type="number"
            min="0"
            placeholder="Max price"
            value={maxPrice}
            onChange={(e) => { setMaxPrice(e.target.value); setPage(1) }}
            className="px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
          />
        </div>
      </div>

      {/* Products Table */}
      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full min-w-[800px]">
            <thead className="bg-secondary-50 dark:bg-secondary-800">
              <tr>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Product</th>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">SKU</th>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Category</th>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Price</th>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Stock</th>
                <th className="px-4 py-3 text-left text-xs font-medium text-text-secondary uppercase tracking-wider">Status</th>
                <th className="px-4 py-3 text-right text-xs font-medium text-text-secondary uppercase tracking-wider">Actions</th>
              </tr>
            </thead>
            <tbody className="bg-surface divide-y divide-secondary-200 dark:divide-secondary-700">
              {filteredProducts.length === 0 ? (
                <tr>
                  <td colSpan="7" className="px-4 py-8 text-center text-text-secondary">
                    No products found
                  </td>
                </tr>
              ) : (
                filteredProducts.map((product) => (
                  <tr key={product.id} className="hover:bg-secondary-50 dark:hover:bg-secondary-800">
                    <td className="px-4 py-3">
                      <div className="flex items-center">
                        {product.primaryImage || (product.images && product.images.length > 0) ? (
                          <img
                            src={product.primaryImage || product.images[0]}
                            alt={product.name}
                            className="w-10 h-10 object-cover rounded-lg mr-3"
                          />
                        ) : (
                          <div className="w-10 h-10 bg-secondary-200 dark:bg-secondary-700 rounded-lg mr-3 flex items-center justify-center">
                            <span className="text-xs text-text-secondary">No Image</span>
                          </div>
                        )}
                        <div>
                          <div className="text-sm font-medium text-text-primary">{product.name}</div>
                          <div className="text-sm text-text-secondary">{product.brand}</div>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <span className="text-sm text-text-primary">{product.sku}</span>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <span className="text-sm text-text-primary">{product.category || 'N/A'}</span>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <div className="text-sm">
                        <span className="font-medium text-text-primary">{formatCurrency(product.price)}</span>
                        {product.originalPrice > product.price && (
                          <span className="text-text-secondary line-through ml-2">
                            {formatCurrency(product.originalPrice)}
                          </span>
                        )}
                      </div>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <span className={`text-sm font-medium ${
                        product.stockQuantity === 0 ? 'text-error' :
                        product.stockQuantity < 10 ? 'text-yellow-600 dark:text-yellow-400' : 'text-accent-600 dark:text-accent-400'
                      }`}>
                        {product.stockQuantity}
                      </span>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <button
                        onClick={() => handleToggleStatus(product)}
                        className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${
                          product.status === 'ACTIVE'
                            ? 'bg-accent-100 dark:bg-accent-900 text-accent-800 dark:text-accent-200'
                            : 'bg-secondary-100 dark:bg-secondary-800 text-text-secondary'
                        }`}
                      >
                        {product.status === 'ACTIVE' ? (
                          <>
                            <Eye className="h-3 w-3 mr-1" />
                            Active
                          </>
                        ) : (
                          <>
                            <EyeOff className="h-3 w-3 mr-1" />
                            Inactive
                          </>
                        )}
                      </button>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap text-right text-sm font-medium">
                      <Link
                        to={`/admin/products/${product.id}/edit`}
                        className="text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300 mr-3"
                      >
                        <Edit className="h-4 w-4" />
                      </Link>
                      <button
                        onClick={() => handleDelete(product.id)}
                        className="text-error hover:text-error/80"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        {pagination.totalPages > 1 && (
          <div className="flex items-center justify-between px-4 py-3 border-t border-secondary-200 dark:border-secondary-700">
            <p className="text-sm text-text-secondary">
              Page {pagination.page} of {pagination.totalPages} ({pagination.total} products)
            </p>
            <div className="flex items-center space-x-2">
              <button
                onClick={() => setPage(p => Math.max(1, p - 1))}
                disabled={page <= 1}
                className="p-2 rounded-lg border border-secondary-300 disabled:opacity-50 dark:border-secondary-600"
              >
                <ChevronLeft className="h-4 w-4" />
              </button>
              <button
                onClick={() => setPage(p => Math.min(pagination.totalPages, p + 1))}
                disabled={page >= pagination.totalPages}
                className="p-2 rounded-lg border border-secondary-300 disabled:opacity-50 dark:border-secondary-600"
              >
                <ChevronRight className="h-4 w-4" />
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Delete Confirmation Dialog */}
      <ConfirmDialog
        isOpen={deleteConfirm.isOpen}
        onClose={() => setDeleteConfirm({ isOpen: false, productId: null })}
        onConfirm={confirmDelete}
        title="Delete Product"
        message="Are you sure you want to delete this product? This action cannot be undone."
        confirmText="Delete"
        cancelText="Cancel"
        type="danger"
      />
    </div>
  )
}

export default ProductManagement
