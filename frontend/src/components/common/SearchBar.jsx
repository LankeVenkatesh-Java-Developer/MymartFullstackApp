import { useState, useEffect, useMemo } from 'react'
import { useNavigate } from 'react-router-dom'
import { Search, X } from 'lucide-react'
import { useDispatch, useSelector } from 'react-redux'
import { setFilters } from '../../store/slices/productsSlice'
import { debounce } from '../../utils/formatters'

const SearchBar = () => {
  const [searchTerm, setSearchTerm] = useState('')
  const navigate = useNavigate()
  const dispatch = useDispatch()
  const { filters } = useSelector(state => state.products)

  // Sync search term with filters (e.g. when cleared elsewhere)
  useEffect(() => {
    setSearchTerm(filters.search || '')
  }, [filters.search])

  // Stable debounced dispatcher — recreating it every render would let
  // stale timeouts fire and cause duplicate dispatches.
  const debouncedSearch = useMemo(
    () => debounce((value) => dispatch(setFilters({ search: value })), 500),
    [dispatch]
  )

  const handleSearch = (e) => {
    e.preventDefault()
    if (searchTerm.trim()) {
      navigate(`/products?search=${encodeURIComponent(searchTerm)}`)
    } else {
      navigate('/products')
    }
  }

  const handleClear = () => {
    setSearchTerm('')
    dispatch(setFilters({ search: '' }))
    navigate('/products')
  }

  return (
    <form onSubmit={handleSearch} className="relative">
      <div className="flex items-center">
        <input
          type="text"
          value={searchTerm}
          onChange={(e) => {
            setSearchTerm(e.target.value)
            debouncedSearch(e.target.value)
          }}
          placeholder="Search products..."
          className="w-full pl-4 pr-12 py-2 border border-secondary-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-primary-500 focus:border-transparent dark:bg-secondary-800 dark:border-secondary-600 dark:text-text-primary"
        />
        {searchTerm && (
          <button
            type="button"
            onClick={handleClear}
            className="absolute right-12 p-1 text-text-secondary hover:text-text-primary dark:text-text-secondary dark:hover:text-text-primary"
          >
            <X className="h-4 w-4" />
          </button>
        )}
        <button
          type="submit"
          className="absolute right-1 p-2 bg-primary-600 hover:bg-primary-700 dark:bg-primary-500 dark:hover:bg-primary-600 text-white rounded-lg transition-colors"
        >
          <Search className="h-5 w-5" />
        </button>
      </div>
    </form>
  )
}

export default SearchBar
