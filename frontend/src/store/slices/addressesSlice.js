import { createSlice } from '@reduxjs/toolkit'

const initialState = {
  addresses: [],
  loading: false,
  error: null,
}

const addressesSlice = createSlice({
  name: 'addresses',
  initialState,
  reducers: {
    setAddresses: (state, action) => {
      state.addresses = action.payload
    },
    setLoading: (state, action) => {
      state.loading = action.payload
    },
    setError: (state, action) => {
      state.error = action.payload
    },
    addAddress: (state, action) => {
      state.addresses.push(action.payload)
    },
    updateAddress: (state, action) => {
      const index = state.addresses.findIndex(a => a.id === action.payload.id)
      if (index !== -1) {
        state.addresses[index] = action.payload
      }
    },
    deleteAddress: (state, action) => {
      state.addresses = state.addresses.filter(a => a.id !== action.payload)
    },
    setDefaultAddress: (state, action) => {
      state.addresses.forEach(addr => {
        addr.isDefault = addr.id === action.payload
      })
    },
  },
})

export const {
  setAddresses,
  setLoading,
  setError,
  addAddress,
  updateAddress,
  deleteAddress,
  setDefaultAddress,
} = addressesSlice.actions

export default addressesSlice.reducer
