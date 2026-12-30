import { useState, useEffect, useCallback } from 'react'
import { useSearchParams, useNavigate } from 'react-router-dom'
import ProductCard from '../../components/common/ProductCard'
import { ChevronLeft, ChevronRight, Filter, Grid, List } from 'lucide-react'
import { ProductGridSkeleton } from '../../components/common/Skeleton'
import { productService } from '../../services/api/productService'
import { categoryService } from '../../services/api/categoryService'
import { mapProduct, mapCategory, mapPage, unwrap } from '../../utils/apiMappers'

const SORT_MAP = {
  popularity: 'popular',
  price_low_high: 'price_low_high',
  price_high_low: 'price_high_low',
  newest: 'newest',
  rating: 'rating',
}

const ProductListingPage = () => {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const [products, setProducts] = useState([])
  const [categories, setCategories] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [showFilters, setShowFilters] = useState(false)
  const [viewMode, setViewMode] = useState('grid')

  const [search, setSearch] = useState(searchParams.get('search') || '')
  const [category, setCategory] = useState(searchParams.get('category') ? Number(searchParams.get('category')) : null)
  const [priceRange, setPriceRange] = useState([0, 100000])
  const [rating, setRating] = useState(null)
  const [inStockOnly, setInStockOnly] = useState(false)
  const [sort, setSort] = useState('newest')
  const [page, setPage] = useState(1)
  const [pagination, setPagination] = useState({ page: 1, limit: 12, total: 0, totalPages: 0 })

  const flag = ['featured', 'trending', 'bestseller', 'latest', 'offers'].find(f => searchParams.get(f) === 'true')

  // Keep filters in sync with the URL (header search navigates with ?search=...)
  useEffect(() => {
    const urlSearch = searchParams.get('search') || ''
    const urlCategory = searchParams.get('category') ? Number(searchParams.get('category')) : null
    setSearch(prev => (prev === urlSearch ? prev : urlSearch))
    setCategory(prev => (prev === urlCategory ? prev : urlCategory))
    setPage(1)
  }, [searchParams])

  useEffect(() => {
    categoryService.getCategoryTree()
      .then(res => {
        const tree = unwrap(res)?.categories || []
        const flatten = (nodes, depth = 0) => nodes.flatMap(node => [
          { ...mapCategory(node), depth },
          ...flatten(node.children || [], depth + 1),
        ])
        setCategories(flatten(tree))
      })
      .catch(() => setCategories([]))
  }, [])

  const fetchProducts = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      if (flag) {
        const res = await productService[`get${flag === 'bestseller' ? 'BestSellers' : flag === 'offers' ? 'SpecialOffers' : flag[0].toUpperCase() + flag.slice(1) + (flag === 'latest' ? 'Arrivals' : 'Products')}`]()
        const list = (unwrap(res)?.products || []).map(mapProduct)
        setProducts(list)
        setPagination({ page: 1, limit: list.length || 12, total: list.length, totalPages: 1 })
      } else {
        const params = {
          search: search || undefined,
          categoryId: category || undefined,
          minPrice: priceRange[0] > 0 ? priceRange[0] : undefined,
          maxPrice: priceRange[1] < 100000 ? priceRange[1] : undefined,
          inStock: inStockOnly || undefined,
          sort: SORT_MAP[sort] || sort,
          page,
          limit: 12,
        }
        const res = await productService.getProducts(params)
        const data = mapPage(unwrap(res), mapProduct)
        setProducts(data.items)
        setPagination({ page: data.page, limit: data.limit, total: data.total, totalPages: data.totalPages })
      }
    } catch (err) {
      setError(err.apiMessage || err.message || 'Failed to load products')
      setProducts([])
    } finally {
      setLoading(false)
    }
  }, [flag, search, category, priceRange, inStockOnly, sort, page])

  useEffect(() => {
    void Promise.resolve().then(fetchProducts)
  }, [fetchProducts])

  const displayedProducts = rating ? products.filter(p => Number(p.rating) >= rating) : products

  const handleSearch = (e) => {
    e.preventDefault()
    // Single source of truth: the URL. The sync effect above updates state
    // and fetchProducts runs once via its own effect — no double fetch.
    const params = new URLSearchParams()
    if (search.trim()) params.set('search', search.trim())
    if (category) params.set('category', String(category))
    navigate({ pathname: '/products', search: params.toString() ? `?${params}` : '' })
  }

  const handlePageChange = (newPage) => {
    if (newPage >= 1 && newPage <= pagination.totalPages) setPage(newPage)
  }

  const totalPages = pagination.totalPages

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      {/* Header */}
      <div className="mb-8">
        <h1 className="text-3xl font-bold text-text-primary mb-2">Products</h1>
        <p className="text-text-secondary">
          {pagination.total} products found
        </p>
      </div>

      {/* Search */}
      <form onSubmit={handleSearch} className="mb-6">
        <div className="flex gap-2">
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search products..."
            className="flex-1 px-4 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
          />
          <button type="submit" className="btn-primary px-6">Search</button>
        </div>
      </form>

      <div className="flex flex-col lg:flex-row gap-8">
        {/* Filters Sidebar */}
        <aside className={`
          lg:w-64 flex-shrink-0
          ${showFilters ? 'block' : 'hidden lg:block'}
        `}>
          <div className="card p-6 sticky top-24 border border-secondary-200 dark:border-secondary-700">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-semibold text-text-primary">Filters</h2>
              <button
                onClick={() => setShowFilters(false)}
                className="lg:hidden text-text-secondary hover:text-text-primary"
              >
                ×
              </button>
            </div>

            {/* Category Filter */}
            <div className="mb-6">
              <h3 className="font-medium text-text-primary mb-3">Category</h3>
              <div className="space-y-2 max-h-48 overflow-y-auto">
                <label className="flex items-center">
                  <input
                    type="radio"
                    name="category"
                    checked={!category}
                    onChange={() => { setCategory(null); setPage(1); }}
                    className="mr-2"
                  />
                  <span className="text-sm text-text-secondary">All Categories</span>
                </label>
                {categories.map((cat) => (
                  <label key={cat.id} className="flex items-center">
                    <input
                      type="radio"
                      name="category"
                      checked={category === cat.id}
                      onChange={() => { setCategory(cat.id); setPage(1); }}
                      className="mr-2"
                    />
                    <span className="text-sm text-text-secondary" style={{ paddingLeft: `${(cat.depth || 0) * 12}px` }}>
                      {cat.depth > 0 ? '— ' : ''}{cat.name}
                    </span>
                  </label>
                ))}
              </div>
            </div>

            {/* Price Range */}
            <div className="mb-6">
              <h3 className="font-medium text-text-primary mb-3">Price Range</h3>
              <div className="space-y-2">
                {[
                  { label: 'All Prices', range: [0, 100000] },
                  { label: 'Under ₹1,000', range: [0, 1000] },
                  { label: '₹1,000 - ₹5,000', range: [1000, 5000] },
                  { label: 'Above ₹5,000', range: [5000, 100000] },
                ].map((opt) => (
                  <label key={opt.label} className="flex items-center">
                    <input
                      type="radio"
                      name="priceRange"
                      checked={priceRange[0] === opt.range[0] && priceRange[1] === opt.range[1]}
                      onChange={() => { setPriceRange(opt.range); setPage(1); }}
                      className="mr-2"
                    />
                    <span className="text-sm text-text-secondary">{opt.label}</span>
                  </label>
                ))}
              </div>
            </div>

            {/* Rating Filter */}
            <div className="mb-6">
              <h3 className="font-medium text-text-primary mb-3">Rating</h3>
              <div className="space-y-2">
                {[4, 3, 2, 1].map((r) => (
                  <label key={r} className="flex items-center">
                    <input
                      type="radio"
                      name="rating"
                      checked={rating === r}
                      onChange={() => setRating(rating === r ? null : r)}
                      className="mr-2"
                    />
                    <span className="text-sm text-text-secondary">{r}+ Stars</span>
                  </label>
                ))}
              </div>
            </div>

            {/* Availability Filter */}
            <div>
              <h3 className="font-medium text-text-primary mb-3">Availability</h3>
              <label className="flex items-center">
                <input
                  type="checkbox"
                  checked={inStockOnly}
                  onChange={(e) => { setInStockOnly(e.target.checked); setPage(1); }}
                  className="mr-2"
                />
                <span className="text-sm text-text-secondary">In Stock Only</span>
              </label>
            </div>
          </div>
        </aside>

        {/* Main Content */}
        <div className="flex-1">
          {/* Toolbar */}
          <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 mb-6">
            <div className="flex items-center space-x-4 w-full sm:w-auto">
              <button
                onClick={() => setShowFilters(!showFilters)}
                className="lg:hidden flex items-center space-x-2 btn-outline flex-1 sm:flex-none justify-center"
              >
                <Filter className="h-4 w-4" />
                <span>Filters</span>
                {showFilters && <span className="ml-1">(Active)</span>}
              </button>
              <span className="text-sm text-text-secondary">
                {displayedProducts.length} of {pagination.total} products
              </span>
            </div>

            <div className="flex items-center space-x-4">
              {/* View Mode Toggle */}
              <div className="flex items-center space-x-2">
                <button
                  onClick={() => setViewMode('grid')}
                  className={`p-2 rounded ${viewMode === 'grid' ? 'bg-primary-600 text-white dark:bg-primary-500' : 'bg-secondary-100 text-text-secondary dark:bg-secondary-800'}`}
                >
                  <Grid className="h-4 w-4" />
                </button>
                <button
                  onClick={() => setViewMode('list')}
                  className={`p-2 rounded ${viewMode === 'list' ? 'bg-primary-600 text-white dark:bg-primary-500' : 'bg-secondary-100 text-text-secondary dark:bg-secondary-800'}`}
                >
                  <List className="h-4 w-4" />
                </button>
              </div>

              {/* Sort */}
              <select
                value={sort}
                onChange={(e) => { setSort(e.target.value); setPage(1); }}
                className="px-3 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 text-sm dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
              >
                <option value="popularity">Popularity</option>
                <option value="price_low_high">Price: Low to High</option>
                <option value="price_high_low">Price: High to Low</option>
                <option value="newest">Newest Arrivals</option>
                <option value="rating">Customer Rating</option>
              </select>
            </div>
          </div>

          {/* Products Grid */}
          {loading ? (
            <ProductGridSkeleton count={8} />
          ) : error ? (
            <div className="text-center py-12">
              <p className="text-error text-lg mb-4">{error}</p>
              <button onClick={fetchProducts} className="btn-primary">Retry</button>
            </div>
          ) : displayedProducts.length === 0 ? (
            <div className="text-center py-12">
              <p className="text-text-secondary text-lg">No products found matching your criteria.</p>
            </div>
          ) : (
            <>
              <div className={`
                ${viewMode === 'grid'
                  ? 'grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6'
                  : 'space-y-4'
                }
              `}>
                {displayedProducts.map((product) => (
                  <ProductCard key={product.id} product={product} />
                ))}
              </div>

              {/* Pagination */}
              {totalPages > 1 && (
                <div className="flex items-center justify-center mt-8 space-x-2">
                  <button
                    onClick={() => handlePageChange(page - 1)}
                    disabled={page === 1}
                    className="p-2 rounded-lg border border-secondary-300 disabled:opacity-50 disabled:cursor-not-allowed hover:bg-secondary-50 dark:border-secondary-600 dark:hover:bg-secondary-800"
                  >
                    <ChevronLeft className="h-5 w-5" />
                  </button>

                  {[...Array(totalPages)].map((_, i) => (
                    <button
                      key={i + 1}
                      onClick={() => handlePageChange(i + 1)}
                      className={`px-4 py-2 rounded-lg ${
                        page === i + 1
                          ? 'bg-primary-600 text-white dark:bg-primary-500'
                          : 'border border-secondary-300 hover:bg-secondary-50 dark:border-secondary-600 dark:hover:bg-secondary-800'
                      }`}
                    >
                      {i + 1}
                    </button>
                  ))}

                  <button
                    onClick={() => handlePageChange(page + 1)}
                    disabled={page === totalPages}
                    className="p-2 rounded-lg border border-secondary-300 disabled:opacity-50 disabled:cursor-not-allowed hover:bg-secondary-50 dark:border-secondary-600 dark:hover:bg-secondary-800"
                  >
                    <ChevronRight className="h-5 w-5" />
                  </button>
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  )
}

export default ProductListingPage
