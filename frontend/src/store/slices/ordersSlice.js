import { createSlice, createAsyncThunk } from '@reduxjs/toolkit'
import { orderService } from '../../services/api/orderService'
import { mapOrder, mapPage, unwrap } from '../../utils/apiMappers'

// Async thunks
export const fetchOrders = createAsyncThunk(
  'orders/fetchOrders',
  async (params = {}) => {
    const response = await orderService.getOrders(params)
    return response
  }
)

export const fetchOrderById = createAsyncThunk(
  'orders/fetchOrderById',
  async (id) => {
    const response = await orderService.getOrderById(id)
    return response
  }
)

export const createOrder = createAsyncThunk(
  'orders/createOrder',
  async (orderData) => {
    const response = await orderService.createOrder(orderData)
    return response
  }
)

export const updateOrderStatus = createAsyncThunk(
  'orders/updateOrderStatus',
  async ({ id, status }) => {
    const response = await orderService.updateOrderStatus(id, status)
    return response
  }
)

export const cancelOrder = createAsyncThunk(
  'orders/cancelOrder',
  async ({ id, reason }) => {
    const response = await orderService.cancelOrder(id, reason)
    return response
  }
)

export const fetchOrderHistory = createAsyncThunk(
  'orders/fetchOrderHistory',
  async () => {
    const response = await orderService.getOrderHistory()
    return response
  }
)

export const fetchAdminOrders = createAsyncThunk(
  'orders/fetchAdminOrders',
  async (params = {}) => {
    const response = await orderService.getAdminOrders(params)
    return response
  }
)

const initialState = {
  orders: [],
  selectedOrder: null,
  adminOrders: [],
  loading: false,
  error: null,
  filters: {
    status: null,
    search: '',
    dateRange: null,
  },
  pagination: {
    page: 1,
    limit: 10,
    total: 0,
    totalPages: 0,
  },
}

const ordersSlice = createSlice({
  name: 'orders',
  initialState,
  reducers: {
    setSelectedOrder: (state, action) => {
      state.selectedOrder = action.payload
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
    // Fetch orders
    builder
      .addCase(fetchOrders.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(fetchOrders.fulfilled, (state, action) => {
        state.loading = false
        const page = mapPage(unwrap(action.payload), mapOrder)
        state.orders = page.items
        state.pagination = { page: page.page, limit: page.limit, total: page.total, totalPages: page.totalPages }
      })
      .addCase(fetchOrders.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to fetch orders'
      })

    // Fetch order by ID
    builder
      .addCase(fetchOrderById.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(fetchOrderById.fulfilled, (state, action) => {
        state.loading = false
        state.selectedOrder = mapOrder(unwrap(action.payload))
      })
      .addCase(fetchOrderById.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to fetch order'
      })

    // Create order
    builder
      .addCase(createOrder.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(createOrder.fulfilled, (state, action) => {
        state.loading = false
        state.orders.unshift(mapOrder(unwrap(action.payload)))
      })
      .addCase(createOrder.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to create order'
      })

    // Update order status
    builder
      .addCase(updateOrderStatus.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(updateOrderStatus.fulfilled, (state, action) => {
        state.loading = false
        const updated = mapOrder(unwrap(action.payload))
        const index = state.orders.findIndex(o => o.id === updated.id)
        if (index !== -1) {
          state.orders[index] = updated
        }
        if (state.selectedOrder?.id === updated.id) {
          state.selectedOrder = updated
        }
      })
      .addCase(updateOrderStatus.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to update order status'
      })

    // Cancel order
    builder
      .addCase(cancelOrder.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(cancelOrder.fulfilled, (state, action) => {
        state.loading = false
        const updated = mapOrder(unwrap(action.payload))
        const index = state.orders.findIndex(o => o.id === updated.id)
        if (index !== -1) {
          state.orders[index] = updated
        }
        if (state.selectedOrder?.id === updated.id) {
          state.selectedOrder = updated
        }
      })
      .addCase(cancelOrder.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to cancel order'
      })

    // Fetch order history
    builder
      .addCase(fetchOrderHistory.fulfilled, (state, action) => {
        state.orders = mapPage(unwrap(action.payload), mapOrder).items
      })

    // Fetch admin orders
    builder
      .addCase(fetchAdminOrders.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(fetchAdminOrders.fulfilled, (state, action) => {
        state.loading = false
        const page = mapPage(unwrap(action.payload), mapOrder)
        state.adminOrders = page.items
        state.pagination = { page: page.page, limit: page.limit, total: page.total, totalPages: page.totalPages }
      })
      .addCase(fetchAdminOrders.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to fetch admin orders'
      })
  },
})

export const {
  setSelectedOrder,
  setFilters,
  clearFilters,
  setPagination,
  clearError,
} = ordersSlice.actions

export default ordersSlice.reducer
