import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import ProductCard from '../../components/common/ProductCard'
import CategoryCard from '../../components/common/CategoryCard'
import { ArrowRight, Truck, Shield, CreditCard, Headphones, Loader2 } from 'lucide-react'
import { productService } from '../../services/api/productService'
import { categoryService } from '../../services/api/categoryService'
import { mapProduct, mapCategory, unwrap } from '../../utils/apiMappers'

const HomePage = () => {
  const [categories, setCategories] = useState([])
  const [featuredProducts, setFeaturedProducts] = useState([])
  const [trendingProducts, setTrendingProducts] = useState([])
  const [bestSellers, setBestSellers] = useState([])
  const [latestArrivals, setLatestArrivals] = useState([])
  const [specialOffers, setSpecialOffers] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const [catRes, featRes, trendRes, bestRes, latestRes, offersRes] = await Promise.all([
          categoryService.getCategories({ status: 'ACTIVE', limit: 100 }),
          productService.getFeaturedProducts(),
          productService.getTrendingProducts(),
          productService.getBestSellers(),
          productService.getLatestArrivals(),
          productService.getSpecialOffers(),
        ])
        const catPage = unwrap(catRes)
        const catList = catPage?.content || catPage?.categories || []
        setCategories(catList.map(mapCategory))
        setFeaturedProducts((unwrap(featRes)?.products || []).map(mapProduct))
        setTrendingProducts((unwrap(trendRes)?.products || []).map(mapProduct))
        setBestSellers((unwrap(bestRes)?.products || []).map(mapProduct))
        setLatestArrivals((unwrap(latestRes)?.products || []).map(mapProduct))
        setSpecialOffers((unwrap(offersRes)?.products || []).map(mapProduct))
      } catch (err) {
        setError(err.apiMessage || err.message || 'Failed to load homepage data')
      } finally {
        setLoading(false)
      }
    }
    load()
  }, [])

  const renderProductSection = (title, products, viewAllLink) => (
    <section className="py-12">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between mb-8">
          <h2 className="text-3xl font-bold text-text-primary">{title}</h2>
          <Link to={viewAllLink} className="flex items-center text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300 font-medium transition-colors">
            View All <ArrowRight className="ml-2 h-4 w-4" />
          </Link>
        </div>
        {products.length === 0 ? (
          <p className="text-text-secondary text-center py-8">No products available yet.</p>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
            {products.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
        )}
      </div>
    </section>
  )

  if (loading) {
    return (
      <div className="flex items-center justify-center py-24">
        <Loader2 className="h-10 w-10 animate-spin text-primary-600 dark:text-primary-400" />
      </div>
    )
  }

  if (error) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-16 text-center">
        <p className="text-error text-lg mb-4">{error}</p>
        <button onClick={() => window.location.reload()} className="btn-primary">Retry</button>
      </div>
    )
  }

  return (
    <div className="min-h-screen">
      {/* Hero Banner */}
      <section className="bg-gradient-to-r from-primary-600 to-primary-800 text-white py-16 dark:from-primary-800 dark:to-primary-900">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-8 items-center">
            <div>
              <h1 className="text-4xl md:text-5xl font-bold mb-4">
                Welcome to MyMart
              </h1>
              <p className="text-xl mb-8 text-primary-100 dark:text-primary-200">
                Your trusted destination for quality products at unbeatable prices
              </p>
              <div className="flex flex-col sm:flex-row gap-4">
                <Link to="/products" className="btn-accent text-lg px-8 py-3">
                  Shop Now
                </Link>
                <Link to="/products?offers=true" className="btn-outline text-lg px-8 py-3 border-white text-white hover:bg-white hover:text-primary-700 dark:hover:bg-white dark:hover:text-primary-800">
                  View Offers
                </Link>
              </div>
            </div>
            <div className="hidden lg:block">
              <img
                src="https://images.unsplash.com/photo-1607082348824-0a96f2a4b9da?w=600"
                alt="Shopping"
                className="rounded-lg shadow-2xl"
              />
            </div>
          </div>
        </div>
      </section>

      {/* Customer Benefits */}
      <section className="py-12 bg-surface">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
            <div className="flex items-center space-x-4 p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
              <Truck className="h-12 w-12 text-primary-600 dark:text-primary-400" />
              <div>
                <h3 className="font-semibold text-text-primary">Free Shipping</h3>
                <p className="text-sm text-text-secondary">On orders above ₹500</p>
              </div>
            </div>
            <div className="flex items-center space-x-4 p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
              <Shield className="h-12 w-12 text-accent-600 dark:text-accent-400" />
              <div>
                <h3 className="font-semibold text-text-primary">Secure Payment</h3>
                <p className="text-sm text-text-secondary">100% secure transactions</p>
              </div>
            </div>
            <div className="flex items-center space-x-4 p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
              <CreditCard className="h-12 w-12 text-primary-600 dark:text-primary-400" />
              <div>
                <h3 className="font-semibold text-text-primary">Easy Returns</h3>
                <p className="text-sm text-text-secondary">7-day return policy</p>
              </div>
            </div>
            <div className="flex items-center space-x-4 p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
              <Headphones className="h-12 w-12 text-accent-600 dark:text-accent-400" />
              <div>
                <h3 className="font-semibold text-text-primary">24/7 Support</h3>
                <p className="text-sm text-text-secondary">We're here to help</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Featured Categories */}
      <section className="py-12">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center justify-between mb-8">
            <h2 className="text-3xl font-bold text-text-primary">Shop by Category</h2>
            <Link to="/products" className="flex items-center text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300 font-medium transition-colors">
              View All <ArrowRight className="ml-2 h-4 w-4" />
            </Link>
          </div>
          {categories.length === 0 ? (
            <p className="text-text-secondary text-center py-8">No categories available yet.</p>
          ) : (
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6 gap-4 md:gap-6">
              {categories.map((category) => (
                <CategoryCard key={category.id} category={category} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* Featured Products */}
      <section className="py-12 bg-secondary-50 dark:bg-secondary-800">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center justify-between mb-8">
            <h2 className="text-3xl font-bold text-text-primary">Featured Products</h2>
            <Link to="/products?featured=true" className="flex items-center text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300 font-medium transition-colors">
              View All <ArrowRight className="ml-2 h-4 w-4" />
            </Link>
          </div>
          {featuredProducts.length === 0 ? (
            <p className="text-text-secondary text-center py-8">No featured products yet.</p>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
              {featuredProducts.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* Trending Products */}
      {trendingProducts.length > 0 && renderProductSection('Trending Now', trendingProducts, '/products?trending=true')}

      {/* Best Sellers */}
      {bestSellers.length > 0 && (
        <section className="py-12 bg-secondary-50 dark:bg-secondary-800">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
            <div className="flex items-center justify-between mb-8">
              <h2 className="text-3xl font-bold text-text-primary">Best Sellers</h2>
              <Link to="/products?bestseller=true" className="flex items-center text-primary-600 hover:text-primary-700 dark:text-primary-400 dark:hover:text-primary-300 font-medium transition-colors">
                View All <ArrowRight className="ml-2 h-4 w-4" />
              </Link>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
              {bestSellers.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          </div>
        </section>
      )}

      {/* Latest Arrivals */}
      {latestArrivals.length > 0 && renderProductSection('Latest Arrivals', latestArrivals, '/products?latest=true')}

      {/* Special Offers */}
      {specialOffers.length > 0 && (
        <section className="py-12 bg-gradient-to-r from-accent-600 to-accent-700 text-white dark:from-accent-700 dark:to-accent-800">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
            <div className="flex items-center justify-between mb-8">
              <h2 className="text-3xl font-bold">Special Offers</h2>
              <Link to="/products?offers=true" className="flex items-center text-white hover:text-accent-100 dark:hover:text-accent-200 font-medium transition-colors">
                View All <ArrowRight className="ml-2 h-4 w-4" />
              </Link>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
              {specialOffers.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          </div>
        </section>
      )}
    </div>
  )
}

export default HomePage
