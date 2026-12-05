import * as yup from 'yup'

export const loginSchema = yup.object({
  email: yup
    .string()
    .email('Invalid email address')
    .required('Email is required'),
  password: yup
    .string()
    .min(6, 'Password must be at least 6 characters')
    .required('Password is required'),
  rememberMe: yup.boolean(),
})

export const registerSchema = yup.object({
  firstName: yup
    .string()
    .min(2, 'First name must be at least 2 characters')
    .required('First name is required'),
  lastName: yup
    .string()
    .min(2, 'Last name must be at least 2 characters')
    .required('Last name is required'),
  email: yup
    .string()
    .email('Invalid email address')
    .required('Email is required'),
  mobile: yup
    .string()
    .matches(/^[6-9]\d{9}$/, 'Invalid mobile number')
    .required('Mobile number is required'),
  password: yup
    .string()
    .min(8, 'Password must be at least 8 characters')
    .matches(/[a-z]/, 'Password must contain at least one lowercase letter')
    .matches(/[A-Z]/, 'Password must contain at least one uppercase letter')
    .matches(/[0-9]/, 'Password must contain at least one number')
    .required('Password is required'),
  confirmPassword: yup
    .string()
    .oneOf([yup.ref('password')], 'Passwords must match')
    .required('Confirm password is required'),
  terms: yup
    .boolean()
    .oneOf([true], 'You must accept the terms and conditions'),
})

export const forgotPasswordSchema = yup.object({
  email: yup
    .string()
    .email('Invalid email address')
    .required('Email is required'),
})

export const resetPasswordSchema = yup.object({
  password: yup
    .string()
    .min(8, 'Password must be at least 8 characters')
    .matches(/[a-z]/, 'Password must contain at least one lowercase letter')
    .matches(/[A-Z]/, 'Password must contain at least one uppercase letter')
    .matches(/[0-9]/, 'Password must contain at least one number')
    .required('Password is required'),
  confirmPassword: yup
    .string()
    .oneOf([yup.ref('password')], 'Passwords must match')
    .required('Confirm password is required'),
})

export const addressSchema = yup.object({
  fullName: yup
    .string()
    .min(2, 'Full name must be at least 2 characters')
    .required('Full name is required'),
  mobile: yup
    .string()
    .matches(/^[6-9]\d{9}$/, 'Invalid mobile number')
    .required('Mobile number is required'),
  addressLine1: yup
    .string()
    .min(5, 'Address line 1 must be at least 5 characters')
    .required('Address line 1 is required'),
  addressLine2: yup.string(),
  city: yup
    .string()
    .required('City is required'),
  state: yup
    .string()
    .required('State is required'),
  postalCode: yup
    .string()
    .matches(/^[1-9][0-9]{5}$/, 'Invalid postal code')
    .required('Postal code is required'),
  country: yup
    .string()
    .required('Country is required'),
  addressType: yup
    .string()
    .oneOf(['Home', 'Office', 'Other'])
    .required('Address type is required'),
  isDefault: yup.boolean(),
})

export const productSchema = yup.object({
  name: yup
    .string()
    .min(3, 'Product name must be at least 3 characters')
    .required('Product name is required'),
  description: yup
    .string()
    .min(10, 'Description must be at least 10 characters')
    .required('Description is required'),
  sku: yup
    .string()
    .required('SKU is required'),
  categoryId: yup
    .string()
    .required('Category is required'),
  brand: yup
    .string()
    .required('Brand is required'),
  price: yup
    .number()
    .positive('Price must be positive')
    .required('Price is required'),
  originalPrice: yup
    .number()
    .positive('Original price must be positive')
    .required('Original price is required'),
  stockQuantity: yup
    .number()
    .integer('Stock quantity must be an integer')
    .min(0, 'Stock quantity cannot be negative')
    .required('Stock quantity is required'),
  images: yup
    .array()
    .min(1, 'At least one image is required')
    .required('Images are required'),
  specifications: yup.object(),
  status: yup
    .string()
    .oneOf(['ACTIVE', 'INACTIVE'])
    .required('Status is required'),
})

export const categorySchema = yup.object({
  name: yup
    .string()
    .min(2, 'Category name must be at least 2 characters')
    .required('Category name is required'),
  description: yup
    .string()
    .min(10, 'Description must be at least 10 characters')
    .required('Description is required'),
  image: yup
    .string()
    .required('Image is required'),
  status: yup
    .string()
    .oneOf(['ACTIVE', 'INACTIVE'])
    .required('Status is required'),
})

export const checkoutSchema = yup.object({
  addressId: yup
    .string()
    .required('Please select a delivery address'),
  paymentMethod: yup
    .string()
    .required('Please select a payment method'),
})
