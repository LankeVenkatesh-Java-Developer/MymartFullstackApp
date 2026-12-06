import { createSlice, createAsyncThunk } from '@reduxjs/toolkit'
import { cartService } from '../../services/api/cartService'
import { mapCart, unwrap } from '../../utils/apiMappers'

const EMPTY_CART = { items: [], subtotal: 0, discount: 0, shipping: 0, tax: 0, total: 0, couponCode: null }

// Async thunks
const thunkError = (err, fallback) => err?.apiMessage || err?.message || fallback

export const fetchCart = createAsyncThunk(
  'cart/fetchCart',
  async (_, { rejectWithValue }) => {
    try {
      const response = await cartService.getCart()
      return response
    } catch (err) {
      return rejectWithValue(thunkError(err, 'Failed to load cart'))
    }
  }
)

export const addToCartItem = createAsyncThunk(
  'cart/addToCartItem',
  async ({ productId, quantity = 1 }, { rejectWithValue }) => {
    try {
      const response = await cartService.addToCart(productId, quantity)
      return response
    } catch (err) {
      return rejectWithValue(thunkError(err, 'Failed to add to cart'))
    }
  }
)

export const updateCartItem = createAsyncThunk(
  'cart/updateCartItem',
  async ({ itemId, quantity }, { rejectWithValue }) => {
    try {
      const response = await cartService.updateCartItem(itemId, quantity)
      return response
    } catch (err) {
      return rejectWithValue(thunkError(err, 'Failed to update cart item'))
    }
  }
)

export const removeCartItem = createAsyncThunk(
  'cart/removeCartItem',
  async (itemId, { rejectWithValue }) => {
    try {
      const response = await cartService.removeFromCart(itemId)
      return { itemId, response }
    } catch (err) {
      return rejectWithValue(thunkError(err, 'Failed to remove cart item'))
    }
  }
)

export const clearCartItems = createAsyncThunk(
  'cart/clearCartItems',
  async (_, { rejectWithValue }) => {
    try {
      await cartService.clearCart()
      return EMPTY_CART
    } catch (err) {
      return rejectWithValue(thunkError(err, 'Failed to clear cart'))
    }
  }
)

export const applyCoupon = createAsyncThunk(
  'cart/applyCoupon',
  async (couponCode, { rejectWithValue }) => {
    try {
      const response = await cartService.applyCoupon(couponCode)
      return response
    } catch (err) {
      return rejectWithValue(thunkError(err, 'Failed to apply coupon'))
    }
  }
)

export const removeCoupon = createAsyncThunk(
  'cart/removeCoupon',
  async (_, { rejectWithValue }) => {
    try {
      const response = await cartService.removeCoupon()
      return response
    } catch (err) {
      return rejectWithValue(thunkError(err, 'Failed to remove coupon'))
    }
  }
)

const initialState = {
  cart: EMPTY_CART,
  loading: false,
  error: null,
}

const cartSlice = createSlice({
  name: 'cart',
  initialState,
  reducers: {
    clearError: (state) => {
      state.error = null
    },
  },
  extraReducers: (builder) => {
    builder
      // Fetch cart
      .addCase(fetchCart.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(fetchCart.fulfilled, (state, action) => {
        state.loading = false
        state.cart = mapCart(unwrap(action.payload))
      })
      .addCase(fetchCart.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to load cart'
      })

      // Add to cart
      .addCase(addToCartItem.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(addToCartItem.fulfilled, (state, action) => {
        state.loading = false
        state.cart = mapCart(unwrap(action.payload))
      })
      .addCase(addToCartItem.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to add to cart'
      })

      // Update cart item
      .addCase(updateCartItem.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(updateCartItem.fulfilled, (state, action) => {
        state.loading = false
        state.cart = mapCart(unwrap(action.payload))
      })
      .addCase(updateCartItem.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to update cart item'
      })

      // Remove cart item
      .addCase(removeCartItem.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(removeCartItem.fulfilled, (state, action) => {
        state.loading = false
        const payload = action.payload?.response
        if (payload && unwrap(payload)) {
          state.cart = mapCart(unwrap(payload))
        } else {
          state.cart.items = state.cart.items.filter(item => item.id !== action.payload.itemId)
          state.cart.subtotal = state.cart.items.reduce((sum, item) => sum + (item.total || 0), 0)
          state.cart.total = state.cart.subtotal - (state.cart.discount || 0) + (state.cart.shipping || 0) + (state.cart.tax || 0)
        }
      })
      .addCase(removeCartItem.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to remove cart item'
      })

      // Clear cart
      .addCase(clearCartItems.fulfilled, (state) => {
        state.loading = false
        state.cart = EMPTY_CART
      })
      .addCase(clearCartItems.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to clear cart'
      })

      // Apply coupon
      .addCase(applyCoupon.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(applyCoupon.fulfilled, (state, action) => {
        state.loading = false
        state.cart = mapCart(unwrap(action.payload))
      })
      .addCase(applyCoupon.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to apply coupon'
      })

      // Remove coupon
      .addCase(removeCoupon.pending, (state) => {
        state.loading = true
        state.error = null
      })
      .addCase(removeCoupon.fulfilled, (state, action) => {
        state.loading = false
        state.cart = mapCart(unwrap(action.payload))
      })
      .addCase(removeCoupon.rejected, (state, action) => {
        state.loading = false
        state.error = action.payload || 'Failed to remove coupon'
      })
  },
})

export const { clearError } = cartSlice.actions

export default cartSlice.reducer
