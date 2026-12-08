import { createSlice, createAsyncThunk } from '@reduxjs/toolkit'
import { productService } from '../../services/api/productService'
import { mapProduct, mapPage, unwrap } from '../../utils/apiMappers'

// Async thunks
export const fetchProducts = createAsyncThunk(
  'products/fetchProducts',
  async (params = {}) => {
    const response = await productService.getAdminProducts(params)
    return response
  }
)

export const fetchProductById = createAsyncThunk(
  'products/fetchProductById',
  async (id) => {
    const response = await productService.getAdminProductById(id)
    return response
  }
)

export const createProduct = createAsyncThunk(
  'products/createProduct',
  async (productData) => {
    const response = await productService.createProduct(productData)
    return response
  }
)

export const updateProduct = createAsyncThunk(
  'products/updateProduct',
  async ({ id, productData }) => {
    const response = await productService.updateProduct(id, productData)
    return response
  }
)

export const deleteProduct = createAsyncThunk(
  'products/deleteProduct',
  async (id) => {
    await productService.deleteProduct(id)
    return id
  }
)

export const fetchFeaturedProducts = createAsyncThunk(
  'products/fetchFeaturedProducts',
  async () => {
    const response = await productService.getFeaturedProducts()
    return response
  }
)

export const fetchTrendingProducts = createAsyncThunk(
  'products/fetchTrendingProducts',
  async () => {
    const response = await productService.getTrendingProducts()
    return response
  }
)

export const fetchBestSellers = createAsyncThunk(
  'products/fetchBestSellers',
  async () => {
    const response = await productService.getBestSellers()
    return response
  }
)

export const fetchLatestArrivals = createAsyncThunk(
  'products/fetchLatestArrivals',
  async () => {
    const response = await productService.getLatestArrivals()
    return response
  }
)

export const fetchSpecialOffers = createAsyncThunk(
  'products/fetchSpecialOffers',
  async () => {
    const response = await productService.getSpecialOffers()
    return response
  }
)

const initialState = {
  products: [],
  selectedProduct: null,
  featuredProducts: [],
  trendingProducts: [],
  bestSellers: [],
  latestArrivals: [],
  specialOffers: [],
  loading: false,
  error: null,
  filters: {
    category: null,
    priceRange: [0, 100000],
    brand: null,
    rating: null,
    availability: null,
    search: '',
    sort: 'popularity',
  },
  pagination: {
    page: 1,
    limit: 12,
    total: 0,
    totalPages: 0,
  },
}

const productsSlice = createSlice({
  name: 'products',
  initialState,
  reducers: {
    setSelectedProduct: (state, action) => {
      state.selectedProduct = action.payload
    },
    setFilters: (state, action) => {
      state.filters = { ...state.filters, ...action.payload }
    },
    clearFilters: (state) => {
      state.filters = initialState.filters
    },
    setPagination: (state, action) => {
      state.pagination = { ...state.pagination, ...action.payload }
    },
    clearError: (state) => {
      state.error = null
    },
  },
  extraReducers: (builder) => {
    // Fetch products
    builder
      .addCase(fetchProducts.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(fetchProducts.fulfilled, (state, action) => {
        state.loading = false
        const page = mapPage(unwrap(action.payload), mapProduct)
        state.products = page.items
        state.pagination = { page: page.page, limit: page.limit, total: page.total, totalPages: page.totalPages }
      })
      .addCase(fetchProducts.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to fetch products'
      })

    // Fetch product by ID
    builder
      .addCase(fetchProductById.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(fetchProductById.fulfilled, (state, action) => {
        state.loading = false
        state.selectedProduct = mapProduct(unwrap(action.payload))
      })
      .addCase(fetchProductById.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to fetch product'
      })

    // Create product
    builder
      .addCase(createProduct.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(createProduct.fulfilled, (state, action) => {
        state.loading = false
        state.products.unshift(mapProduct(unwrap(action.payload)))
      })
      .addCase(createProduct.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to create product'
      })

    // Update product
    builder
      .addCase(updateProduct.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(updateProduct.fulfilled, (state, action) => {
        state.loading = false
        const updated = mapProduct(unwrap(action.payload))
        const index = state.products.findIndex(p => p.id === updated.id)
        if (index !== -1) {
          state.products[index] = updated
        }
        if (state.selectedProduct?.id === updated.id) {
          state.selectedProduct = updated
        }
      })
      .addCase(updateProduct.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to update product'
      })

    // Delete product
    builder
      .addCase(deleteProduct.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(deleteProduct.fulfilled, (state, action) => {
        state.loading = false
        state.products = state.products.filter(p => p.id !== action.payload)
        if (state.selectedProduct?.id === action.payload) {
          state.selectedProduct = null
        }
      })
      .addCase(deleteProduct.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to delete product'
      })

    // Featured products
    builder
      .addCase(fetchFeaturedProducts.fulfilled, (state, action) => {
        state.featuredProducts = (unwrap(action.payload)?.products || []).map(mapProduct)
      })

    // Trending products
    builder
      .addCase(fetchTrendingProducts.fulfilled, (state, action) => {
        state.trendingProducts = (unwrap(action.payload)?.products || []).map(mapProduct)
      })

    // Best sellers
    builder
      .addCase(fetchBestSellers.fulfilled, (state, action) => {
        state.bestSellers = (unwrap(action.payload)?.products || []).map(mapProduct)
      })

    // Latest arrivals
    builder
      .addCase(fetchLatestArrivals.fulfilled, (state, action) => {
        state.latestArrivals = (unwrap(action.payload)?.products || []).map(mapProduct)
      })

    // Special offers
    builder
      .addCase(fetchSpecialOffers.fulfilled, (state, action) => {
        state.specialOffers = (unwrap(action.payload)?.products || []).map(mapProduct)
      })
  },
})

export const {
  setSelectedProduct,
  setFilters,
  clearFilters,
  setPagination,
  clearError,
} = productsSlice.actions

export default productsSlice.reducer
