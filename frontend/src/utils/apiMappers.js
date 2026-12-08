/**
 * Normalizes backend API payloads into the shapes used by UI components.
 * Backend returns ApiResponse { success, message, data }.
 */

export const unwrap = (apiResponse) => apiResponse?.data ?? null

export const mapProduct = (p) => {
  if (!p) return null
  return {
    ...p,
    id: p.id,
    name: p.name,
    description: p.description || '',
    shortDescription: p.shortDescription || '',
    sku: p.sku || '',
    categoryId: p.categoryId ?? null,
    category: p.category || '',
    brand: p.brand || '',
    taxPercent: Number(p.taxPercent) || 0,
    weight: Number(p.weight) || 0,
    dimensions: p.dimensions || '',
    price: Number(p.price) || 0,
    originalPrice: Number(p.originalPrice) || Number(p.price) || 0,
    discount: Number(p.discount) || 0,
    stockQuantity: p.stockQuantity ?? 0,
    minStockLevel: p.minStockLevel ?? 0,
    images: Array.isArray(p.images) ? p.images : [],
    primaryImage: p.primaryImage || (Array.isArray(p.images) && p.images.length ? p.images[0] : ''),
    specifications: p.specifications || {},
    rating: Number(p.rating) || 0,
    reviewCount: p.reviewCount ?? 0,
    status: p.status || 'ACTIVE',
    isFeatured: !!p.featured,
    isTrending: !!p.trending,
    isBestSeller: !!p.bestSeller,
    isLatest: !!p.latest,
    inStock: p.inStock ?? (p.stockQuantity > 0),
    createdAt: p.createdAt,
  }
}

export const mapCategory = (c) => {
  if (!c) return null
  return {
    ...c,
    id: c.id,
    name: c.name,
    slug: c.slug,
    description: c.description || '',
    image: c.image || c.imageUrl || '',
    imageUrl: c.imageUrl || c.image || '',
    parentId: c.parentId ?? null,
    parentName: c.parentName || null,
    status: c.status || 'ACTIVE',
    featured: !!c.featured,
    sortOrder: c.sortOrder ?? 0,
    displayOrder: c.displayOrder ?? c.sortOrder ?? 0,
    productCount: c.productCount ?? 0,
    children: Array.isArray(c.children) ? c.children.map(mapCategory) : [],
    createdAt: c.createdAt,
  }
}

export const mapAddress = (a) => {
  if (!a) return null
  return {
    ...a,
    id: a.id,
    fullName: a.fullName || '',
    mobile: a.mobile || '',
    addressLine1: a.addressLine1 || '',
    addressLine2: a.addressLine2 || '',
    city: a.city || '',
    state: a.state || '',
    postalCode: a.postalCode || '',
    country: a.country || 'India',
    addressType: a.addressType || 'Home',
    isDefault: !!a.isDefault,
  }
}

export const mapUser = (u) => {
  if (!u) return null
  return {
    ...u,
    id: u.id,
    firstName: u.firstName || '',
    lastName: u.lastName || '',
    fullName: u.fullName || `${u.firstName || ''} ${u.lastName || ''}`.trim(),
    email: u.email || '',
    mobile: u.mobile || '',
    role: u.role || 'CUSTOMER',
    status: u.status || 'ACTIVE',
    createdAt: u.createdAt,
  }
}

export const mapOrder = (o) => {
  if (!o) return null
  const address = o.addressLine1 ? {
    fullName: o.fullName || o.customerName || '',
    mobile: o.mobile || '',
    addressLine1: o.addressLine1 || '',
    addressLine2: o.addressLine2 || '',
    city: o.city || '',
    state: o.state || '',
    postalCode: o.postalCode || '',
    country: o.country || 'India',
  } : null
  return {
    ...o,
    id: o.id,
    orderNumber: o.orderNumber || `ORD-${o.id}`,
    displayId: o.orderNumber || `ORD-${String(o.id).padStart(3, '0')}`,
    userId: o.userId,
    customerName: o.customerName || '',
    customerEmail: o.customerEmail || '',
    items: Array.isArray(o.items) ? o.items.map(i => ({
      productId: i.productId,
      productName: i.productName || i.product?.name || 'Product',
      sku: i.sku || '',
      quantity: i.quantity,
      price: Number(i.price) || 0,
      total: Number(i.total) || 0,
      image: i.image || i.product?.images?.[0] || null,
    })) : [],
    subtotal: Number(o.subtotal) || 0,
    discount: Number(o.discount) || 0,
    shipping: Number(o.shipping) || 0,
    tax: Number(o.tax) || 0,
    total: Number(o.total) || 0,
    status: o.status || 'CREATED',
    paymentMethod: o.paymentMethod || '',
    paymentStatus: o.paymentStatus || 'PENDING',
    couponCode: o.couponCode || null,
    address,
    trackingNumber: o.trackingNumber || null,
    estimatedDelivery: o.estimatedDelivery || null,
    notes: o.notes || null,
    createdAt: o.createdAt,
    updatedAt: o.updatedAt,
  }
}

export const mapNotification = (n) => {
  if (!n) return null
  return {
    ...n,
    id: n.id,
    type: n.type || 'INFO',
    title: n.title || '',
    message: n.message || '',
    read: !!n.read,
    createdAt: n.createdAt,
  }
}

export const mapCart = (cart) => {
  if (!cart) return { items: [], subtotal: 0, discount: 0, shipping: 0, tax: 0, total: 0, couponCode: null }
  return {
    items: (cart.items || []).map(item => ({
      id: item.id,
      productId: item.productId,
      product: mapProduct(item.product),
      quantity: item.quantity,
      price: Number(item.price) || 0,
      total: Number(item.total) || 0,
    })),
    subtotal: Number(cart.subtotal) || 0,
    discount: Number(cart.discount) || 0,
    shipping: Number(cart.shipping) || 0,
    tax: Number(cart.tax) || 0,
    total: Number(cart.total) || 0,
    couponCode: cart.couponCode || null,
  }
}

export const mapPage = (pageResponse, mapper) => {
  if (!pageResponse) return { items: [], page: 1, limit: 12, total: 0, totalPages: 0 }
  return {
    items: (pageResponse.content || []).map(mapper),
    page: pageResponse.page ?? 1,
    limit: pageResponse.limit ?? pageResponse.size ?? 12,
    total: pageResponse.total ?? 0,
    totalPages: pageResponse.totalPages ?? 0,
  }
}
