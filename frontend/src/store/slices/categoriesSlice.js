import { createSlice, createAsyncThunk } from '@reduxjs/toolkit'
import { categoryService } from '../../services/api/categoryService'
import { mapCategory, mapPage, unwrap } from '../../utils/apiMappers'

// Async thunks
export const fetchCategories = createAsyncThunk(
  'categories/fetchCategories',
  async (params = {}) => {
    const response = await categoryService.getAdminCategories(params)
    return response
  }
)

export const fetchCategoryById = createAsyncThunk(
  'categories/fetchCategoryById',
  async (id) => {
    const response = await categoryService.getCategoryById(id)
    return response
  }
)

export const createCategory = createAsyncThunk(
  'categories/createCategory',
  async (categoryData) => {
    const response = await categoryService.createCategory(categoryData)
    return response
  }
)

export const updateCategory = createAsyncThunk(
  'categories/updateCategory',
  async ({ id, categoryData }) => {
    const response = await categoryService.updateCategory(id, categoryData)
    return response
  }
)

export const deleteCategory = createAsyncThunk(
  'categories/deleteCategory',
  async (id, { rejectWithValue }) => {
    try {
      await categoryService.deleteCategory(id)
      return id
    } catch (err) {
      return rejectWithValue(err.response?.data?.message || err.message || 'Failed to delete category')
    }
  }
)

const initialState = {
  categories: [],
  currentCategory: null,
  loading: false,
  error: null,
  pagination: {
    page: 1,
    limit: 20,
    total: 0,
    totalPages: 0,
  },
}

const categoriesSlice = createSlice({
  name: 'categories',
  initialState,
  reducers: {
    clearError: (state) => {
      state.error = null
    },
    setCurrentCategory: (state, action) => {
      state.currentCategory = action.payload
    },
  },
  extraReducers: (builder) => {
    // Fetch categories
    builder
      .addCase(fetchCategories.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(fetchCategories.fulfilled, (state, action) => {
        state.loading = false
        const page = mapPage(unwrap(action.payload), mapCategory)
        state.categories = page.items
        state.pagination = { page: page.page, limit: page.limit, total: page.total, totalPages: page.totalPages }
      })
      .addCase(fetchCategories.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to fetch categories'
      })

    // Fetch category by ID
    builder
      .addCase(fetchCategoryById.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(fetchCategoryById.fulfilled, (state, action) => {
        state.loading = false
        state.currentCategory = mapCategory(unwrap(action.payload))
      })
      .addCase(fetchCategoryById.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to fetch category'
      })

    // Create category
    builder
      .addCase(createCategory.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(createCategory.fulfilled, (state, action) => {
        state.loading = false
        state.categories.push(mapCategory(unwrap(action.payload)))
      })
      .addCase(createCategory.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to create category'
      })

    // Update category
    builder
      .addCase(updateCategory.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(updateCategory.fulfilled, (state, action) => {
        state.loading = false
        const updated = mapCategory(unwrap(action.payload))
        const index = state.categories.findIndex(c => c.id === updated.id)
        if (index !== -1) {
          state.categories[index] = updated
        }
        if (state.currentCategory?.id === updated.id) {
          state.currentCategory = updated
        }
      })
      .addCase(updateCategory.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to update category'
      })

    // Delete category
    builder
      .addCase(deleteCategory.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(deleteCategory.fulfilled, (state, action) => {
        state.loading = false
        state.categories = state.categories.filter(c => c.id !== action.payload)
        if (state.currentCategory?.id === action.payload) {
          state.currentCategory = null
        }
      })
      .addCase(deleteCategory.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to delete category'
      })
  },
})

export const {
  clearError,
  setCurrentCategory,
} = categoriesSlice.actions

export default categoriesSlice.reducer
