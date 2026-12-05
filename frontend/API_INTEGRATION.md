# MyMart API Integration Guide

## Overview
This document describes the API endpoints and integration requirements for the MyMart e-commerce application. The frontend is designed to work with a Java 21 Spring Boot backend with Spring Cloud Microservices.

## Base Configuration

### Environment Variables
```env
VITE_API_BASE_URL=http://localhost:8080/api
```

### Authentication
- **Method**: JWT Bearer Token
- **Header**: `Authorization: Bearer <token>`
- **Storage**: HttpOnly cookies (recommended) or localStorage (fallback)

## API Endpoints

### Authentication Service

#### POST /auth/login
Login user account
```json
Request:
{
  "email": "user@example.com",
  "password": "password123"
}

Response:
{
  "user": {
    "id": 1,
    "firstName": "John",
    "lastName": "Doe",
    "email": "user@example.com",
    "mobile": "9876543210",
    "role": "CUSTOMER"
  },
  "token": "jwt-token-here"
}
```

#### POST /auth/register
Register new user
```json
Request:
{
  "firstName": "John",
  "lastName": "Doe",
  "email": "user@example.com",
  "mobile": "9876543210",
  "password": "password123"
}

Response:
{
  "user": { ... },
  "token": "jwt-token-here"
}
```

#### POST /auth/logout
Logout user
```json
Response:
{
  "message": "Logged out successfully"
}
```

#### POST /auth/forgot-password
Request password reset
```json
Request:
{
  "email": "user@example.com"
}

Response:
{
  "message": "Password reset link sent to your email"
}
```

#### POST /auth/reset-password
Reset password with token
```json
Request:
{
  "token": "reset-token",
  "password": "newpassword123"
}

Response:
{
  "message": "Password reset successfully"
}
```

#### GET /auth/profile
Get current user profile
```json
Response:
{
  "id": 1,
  "firstName": "John",
  "lastName": "Doe",
  "email": "user@example.com",
  "mobile": "9876543210",
  "role": "CUSTOMER"
}
```

#### PUT /auth/profile
Update user profile
```json
Request:
{
  "firstName": "John",
  "lastName": "Doe",
  "email": "user@example.com",
  "mobile": "9876543210"
}

Response:
{
  "message": "Profile updated successfully"
}
```

#### POST /auth/change-password
Change user password
```json
Request:
{
  "currentPassword": "oldpassword",
  "newPassword": "newpassword123"
}

Response:
{
  "message": "Password changed successfully"
}
```

### Product Service

#### GET /products
Get products with filters
```json
Query Parameters:
- page: number (default: 1)
- limit: number (default: 12)
- category: number
- search: string
- sort: string (popularity, price_low_high, price_high_low, newest, rating)
- minPrice: number
- maxPrice: number
- brand: string
- rating: number
- availability: string (in_stock, out_of_stock)

Response:
{
  "products": [
    {
      "id": 1,
      "name": "Product Name",
      "description": "Product description",
      "sku": "SKU-001",
      "categoryId": 1,
      "category": "Electronics",
      "brand": "Brand Name",
      "price": 2999,
      "originalPrice": 4999,
      "discount": 40,
      "stockQuantity": 50,
      "images": ["image1.jpg", "image2.jpg"],
      "rating": 4.5,
      "reviewCount": 128,
      "specifications": { ... },
      "status": "ACTIVE",
      "isFeatured": true,
      "isTrending": true,
      "isBestSeller": true,
      "isLatest": false,
      "createdAt": "2024-01-15T10:00:00Z"
    }
  ],
  "pagination": {
    "page": 1,
    "limit": 12,
    "total": 100,
    "totalPages": 9
  }
}
```

#### GET /products/:id
Get product by ID
```json
Response:
{
  "id": 1,
  "name": "Product Name",
  ...
}
```

#### GET /products/slug/:slug
Get product by slug
```json
Response:
{
  "id": 1,
  "name": "Product Name",
  ...
}
```

#### POST /products
Create new product (Admin only)
```json
Request:
{
  "name": "Product Name",
  "description": "Product description",
  "sku": "SKU-001",
  "categoryId": 1,
  "brand": "Brand Name",
  "price": 2999,
  "originalPrice": 4999,
  "stockQuantity": 50,
  "images": ["image1.jpg"],
  "specifications": { ... },
  "status": "ACTIVE"
}

Response:
{
  "id": 1,
  "message": "Product created successfully"
}
```

#### PUT /products/:id
Update product (Admin only)
```json
Request:
{
  "name": "Updated Product Name",
  ...
}

Response:
{
  "message": "Product updated successfully"
}
```

#### DELETE /products/:id
Delete product (Admin only)
```json
Response:
{
  "message": "Product deleted successfully"
}
```

#### GET /products/search
Search products
```json
Query Parameters:
- q: string (search query)

Response:
{
  "products": [ ... ]
}
```

#### GET /products/featured
Get featured products
```json
Response:
{
  "products": [ ... ]
}
```

#### GET /products/trending
Get trending products
```json
Response:
{
  "products": [ ... ]
}
```

#### GET /products/best-sellers
Get best selling products
```json
Response:
{
  "products": [ ... ]
}
```

#### GET /products/latest
Get latest products
```json
Response:
{
  "products": [ ... ]
}
```

#### GET /products/offers
Get products with offers
```json
Response:
{
  "products": [ ... ]
}
```

### Category Service

#### GET /categories
Get all categories
```json
Query Parameters:
- page: number
- limit: number
- search: string
- status: string (ACTIVE, INACTIVE)

Response:
{
  "categories": [
    {
      "id": 1,
      "name": "Electronics",
      "description": "Latest electronics and gadgets",
      "image": "category-image.jpg",
      "status": "ACTIVE",
      "productCount": 45,
      "createdAt": "2024-01-01T10:00:00Z"
    }
  ],
  "pagination": { ... }
}
```

#### GET /categories/:id
Get category by ID
```json
Response:
{
  "id": 1,
  "name": "Electronics",
  ...
}
```

#### POST /categories
Create category (Admin only)
```json
Request:
{
  "name": "Electronics",
  "description": "Latest electronics and gadgets",
  "image": "category-image.jpg",
  "status": "ACTIVE"
}

Response:
{
  "id": 1,
  "message": "Category created successfully"
}
```

#### PUT /categories/:id
Update category (Admin only)
```json
Request:
{
  "name": "Updated Category Name",
  ...
}

Response:
{
  "message": "Category updated successfully"
}
```

#### DELETE /categories/:id
Delete category (Admin only)
```json
Response:
{
  "message": "Category deleted successfully"
}
```

#### GET /categories/tree
Get category tree structure
```json
Response:
{
  "categories": [
    {
      "id": 1,
      "name": "Electronics",
      "children": [ ... ]
    }
  ]
}
```

#### GET /categories/featured
Get featured categories
```json
Response:
{
  "categories": [ ... ]
}
```

### Cart Service

#### GET /cart
Get user cart
```json
Response:
{
  "items": [
    {
      "id": 1,
      "productId": 1,
      "product": { ... },
      "quantity": 2,
      "price": 2999
    }
  ],
  "subtotal": 5998,
  "discount": 0,
  "shipping": 50,
  "tax": 1080,
  "total": 7128
}
```

#### POST /cart/items
Add item to cart
```json
Request:
{
  "productId": 1,
  "quantity": 2
}

Response:
{
  "message": "Item added to cart"
}
```

#### PUT /cart/items/:itemId
Update cart item quantity
```json
Request:
{
  "quantity": 3
}

Response:
{
  "message": "Cart item updated"
}
```

#### DELETE /cart/items/:itemId
Remove item from cart
```json
Response:
{
  "message": "Item removed from cart"
}
```

#### DELETE /cart
Clear cart
```json
Response:
{
  "message": "Cart cleared"
}
```

#### POST /cart/coupon
Apply coupon code
```json
Request:
{
  "couponCode": "WELCOME10"
}

Response:
{
  "message": "Coupon applied successfully",
  "discount": 100
}
```

#### DELETE /cart/coupon
Remove coupon
```json
Response:
{
  "message": "Coupon removed"
}
```

### Order Service

#### POST /orders
Create new order
```json
Request:
{
  "items": [
    {
      "productId": 1,
      "quantity": 2
    }
  ],
  "addressId": 1,
  "paymentMethod": "UPI"
}

Response:
{
  "id": "ORD-001",
  "message": "Order created successfully"
}
```

#### GET /orders
Get user orders
```json
Query Parameters:
- page: number
- limit: number
- status: string
- search: string

Response:
{
  "orders": [
    {
      "id": "ORD-001",
      "userId": 1,
      "items": [ ... ],
      "subtotal": 5998,
      "discount": 0,
      "shipping": 50,
      "tax": 1080,
      "total": 7128,
      "status": "CREATED",
      "paymentMethod": "UPI",
      "paymentStatus": "PAID",
      "address": { ... },
      "createdAt": "2024-02-01T10:00:00Z",
      "updatedAt": "2024-02-01T10:00:00Z"
    }
  ],
  "pagination": { ... }
}
```

#### GET /orders/:id
Get order by ID
```json
Response:
{
  "id": "ORD-001",
  ...
}
```

#### PUT /orders/:id/status
Update order status (Admin only)
```json
Request:
{
  "status": "PROCESSING"
}

Response:
{
  "message": "Order status updated"
}
```

#### POST /orders/:id/cancel
Cancel order
```json
Request:
{
  "reason": "Customer requested cancellation"
}

Response:
{
  "message": "Order cancelled successfully"
}
```

#### GET /orders/history
Get order history
```json
Response:
{
  "orders": [ ... ]
}
```

#### GET /orders/:id/tracking
Get order tracking information
```json
Response:
{
  "orderId": "ORD-001",
  "status": "SHIPPED",
  "trackingNumber": "TRK123456",
  "estimatedDelivery": "2024-02-10",
  "timeline": [ ... ]
}
```

#### GET /admin/orders
Get all orders (Admin only)
```json
Query Parameters:
- page: number
- limit: number
- status: string
- customerId: number
- startDate: string
- endDate: string

Response:
{
  "orders": [ ... ],
  "pagination": { ... }
}
```

#### PUT /admin/orders/:id
Update order (Admin only)
```json
Request:
{
  "status": "PROCESSING",
  "notes": "Order is being processed"
}

Response:
{
  "message": "Order updated successfully"
}
```

### Payment Service

#### POST /payments/initiate
Initiate payment
```json
Request:
{
  "orderId": "ORD-001",
  "amount": 7128,
  "paymentMethod": "UPI"
}

Response:
{
  "paymentId": "PAY-001",
  "paymentUrl": "https://payment-gateway.com/pay/PAY-001",
  "status": "PENDING"
}
```

#### POST /payments/verify
Verify payment
```json
Request:
{
  "paymentId": "PAY-001"
}

Response:
{
  "status": "SUCCESS",
  "message": "Payment verified successfully"
}
```

#### GET /payments/:paymentId/status
Get payment status
```json
Response:
{
  "paymentId": "PAY-001",
  "status": "SUCCESS",
  "amount": 7128,
  "paymentMethod": "UPI",
  "transactionId": "TXN123456",
  "createdAt": "2024-02-01T10:00:00Z"
}
```

#### POST /payments/refund
Process refund
```json
Request:
{
  "paymentId": "PAY-001",
  "amount": 7128,
  "reason": "Customer requested refund"
}

Response:
{
  "message": "Refund processed successfully"
}
```

#### GET /payments/methods
Get available payment methods
```json
Response:
{
  "methods": [
    {
      "id": "UPI",
      "name": "UPI",
      "description": "Pay using UPI apps",
      "enabled": true
    },
    {
      "id": "CREDIT_CARD",
      "name": "Credit Card",
      "description": "Visa, Mastercard, RuPay",
      "enabled": true
    }
  ]
}
```

### Address Service

#### GET /addresses
Get user addresses
```json
Response:
{
  "addresses": [
    {
      "id": 1,
      "fullName": "John Doe",
      "mobile": "9876543210",
      "addressLine1": "123 Main Street",
      "addressLine2": "Apartment 4B",
      "city": "Mumbai",
      "state": "Maharashtra",
      "postalCode": "400001",
      "country": "India",
      "addressType": "Home",
      "isDefault": true
    }
  ]
}
```

#### GET /addresses/:id
Get address by ID
```json
Response:
{
  "id": 1,
  ...
}
```

#### POST /addresses
Create new address
```json
Request:
{
  "fullName": "John Doe",
  "mobile": "9876543210",
  "addressLine1": "123 Main Street",
  "addressLine2": "Apartment 4B",
  "city": "Mumbai",
  "state": "Maharashtra",
  "postalCode": "400001",
  "country": "India",
  "addressType": "Home",
  "isDefault": true
}

Response:
{
  "id": 1,
  "message": "Address created successfully"
}
```

#### PUT /addresses/:id
Update address
```json
Request:
{
  "fullName": "John Doe",
  ...
}

Response:
{
  "message": "Address updated successfully"
}
```

#### DELETE /addresses/:id
Delete address
```json
Response:
{
  "message": "Address deleted successfully"
}
```

#### PUT /addresses/:id/default
Set address as default
```json
Response:
{
  "message": "Default address updated"
}
```

### Admin Service

#### GET /admin/dashboard/stats
Get dashboard statistics
```json
Response:
{
  "totalRevenue": 125000,
  "totalOrders": 150,
  "totalCustomers": 75,
  "totalProducts": 200,
  "pendingOrders": 12,
  "lowStockProducts": 8
}
```

#### GET /admin/dashboard/revenue
Get revenue chart data
```json
Query Parameters:
- period: string (monthly, weekly, daily)

Response:
{
  "data": [
    { "month": "Jan", "revenue": 45000 },
    { "month": "Feb", "revenue": 52000 }
  ]
}
```

#### GET /admin/dashboard/orders
Get orders chart data
```json
Query Parameters:
- period: string (monthly, weekly, daily)

Response:
{
  "data": [
    { "month": "Jan", "orders": 120 },
    { "month": "Feb", "orders": 150 }
  ]
}
```

#### GET /admin/dashboard/categories
Get category distribution
```json
Response:
{
  "data": [
    { "name": "Electronics", "value": 25 },
    { "name": "Mobiles", "value": 20 }
  ]
}
```

#### GET /admin/dashboard/top-products
Get top selling products
```json
Query Parameters:
- limit: number (default: 5)

Response:
{
  "products": [ ... ]
}
```

#### GET /admin/dashboard/recent-orders
Get recent orders
```json
Query Parameters:
- limit: number (default: 5)

Response:
{
  "orders": [ ... ]
}
```

#### GET /admin/dashboard/recent-customers
Get recent customers
```json
Query Parameters:
- limit: number (default: 5)

Response:
{
  "customers": [ ... ]
}
```

#### GET /admin/dashboard/low-stock
Get low stock products
```json
Response:
{
  "products": [ ... ]
}
```

#### GET /admin/customers
Get all customers (Admin only)
```json
Query Parameters:
- page: number
- limit: number
- search: string
- status: string

Response:
{
  "customers": [ ... ],
  "pagination": { ... }
}
```

#### PUT /admin/customers/:id/status
Update customer status (Admin only)
```json
Request:
{
  "status": "ACTIVE"
}

Response:
{
  "message": "Customer status updated"
}
```

#### GET /admin/customers/:customerId/orders
Get customer orders (Admin only)
```json
Query Parameters:
- page: number
- limit: number

Response:
{
  "orders": [ ... ],
  "pagination": { ... }
}
```

### Notification Service

#### GET /notifications
Get user notifications
```json
Query Parameters:
- page: number
- limit: number
- read: boolean

Response:
{
  "notifications": [
    {
      "id": 1,
      "type": "ORDER_CREATED",
      "title": "Order Created",
      "message": "Your order ORD-001 has been created",
      "read": false,
      "createdAt": "2024-02-01T10:00:00Z"
    }
  ],
  "pagination": { ... }
}
```

#### GET /notifications/unread-count
Get unread notification count
```json
Response:
{
  "count": 5
}
```

#### PUT /notifications/:id/read
Mark notification as read
```json
Response:
{
  "message": "Notification marked as read"
}
```

#### PUT /notifications/read-all
Mark all notifications as read
```json
Response:
{
  "message": "All notifications marked as read"
}
```

#### DELETE /notifications/:id
Delete notification
```json
Response:
{
  "message": "Notification deleted"
}
```

#### GET /notifications/preferences
Get notification preferences
```json
Response:
{
  "emailNotifications": true,
  "smsNotifications": true,
  "pushNotifications": false,
  "orderUpdates": true,
  "promotionalEmails": false
}
```

#### PUT /notifications/preferences
Update notification preferences
```json
Request:
{
  "emailNotifications": true,
  "smsNotifications": true,
  "pushNotifications": false,
  "orderUpdates": true,
  "promotionalEmails": false
}

Response:
{
  "message": "Notification preferences updated"
}
```

### Report Service

#### GET /reports/products
Generate product report
```json
Query Parameters:
- startDate: string
- endDate: string
- categoryId: number

Response:
{
  "data": [ ... ],
  "filename": "product_report.xlsx"
}
```

#### GET /reports/categories
Generate category report
```json
Query Parameters:
- startDate: string
- endDate: string

Response:
{
  "data": [ ... ],
  "filename": "category_report.xlsx"
}
```

#### GET /reports/customers
Generate customer report
```json
Query Parameters:
- startDate: string
- endDate: string

Response:
{
  "data": [ ... ],
  "filename": "customer_report.xlsx"
}
```

#### GET /reports/orders
Generate order report
```json
Query Parameters:
- startDate: string
- endDate: string
- status: string

Response:
{
  "data": [ ... ],
  "filename": "order_report.xlsx"
}
```

#### GET /reports/revenue
Generate revenue report
```json
Query Parameters:
- startDate: string
- endDate: string
- period: string (monthly, weekly, daily)

Response:
{
  "data": [ ... ],
  "filename": "revenue_report.xlsx"
}
```

#### GET /reports/inventory
Generate inventory report
```json
Query Parameters:
- categoryId: number
- stockStatus: string (in_stock, out_of_stock, low_stock)

Response:
{
  "data": [ ... ],
  "filename": "inventory_report.xlsx"
}
```

#### GET /reports/download/:reportType
Download report as Excel file
```json
Query Parameters:
- startDate: string
- endDate: string
- ... (other filters)

Response:
- Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet
- Content-Disposition: attachment; filename="report.xlsx"
- Body: Excel file binary data
```

## Error Handling

### Standard Error Response
```json
{
  "message": "Error message",
  "code": "ERROR_CODE",
  "details": { ... }
}
```

### HTTP Status Codes
- **200**: Success
- **201**: Created
- **400**: Bad Request
- **401**: Unauthorized
- **403**: Forbidden
- **404**: Not Found
- **409**: Conflict
- **422**: Validation Error
- **429**: Too Many Requests
- **500**: Internal Server Error

## Security Considerations

1. **Authentication**: Use JWT tokens with proper expiration
2. **Authorization**: Implement role-based access control (RBAC)
3. **HTTPS**: All API calls must use HTTPS in production
4. **CORS**: Configure CORS properly for frontend domain
5. **Rate Limiting**: Implement rate limiting for API endpoints
6. **Input Validation**: Validate all inputs on backend
7. **SQL Injection**: Use parameterized queries
8. **XSS Protection**: Sanitize all user inputs
9. **CSRF Protection**: Implement CSRF tokens for state-changing operations
10. **Password Security**: Hash passwords using bcrypt or similar

## Integration Notes

1. **Mock Data**: Currently using mock data for frontend development
2. **API Services**: All services are structured for easy backend integration
3. **Error Handling**: Centralized error handling in API interceptor
4. **Loading States**: Loading indicators implemented for all async operations
5. **Caching**: Consider implementing caching for frequently accessed data
6. **Pagination**: Server-side pagination implemented for large datasets
7. **File Uploads**: Support for image uploads in product/category management
8. **Real-time Updates**: Consider WebSocket for real-time notifications

## Testing

### Test Environment
- **Base URL**: `http://localhost:8080/api`
- **Test Credentials**:
  - Admin: `admin@mymart.com` / `password123`
  - Customer: `john.doe@example.com` / `password123`

### API Testing Tools
- Postman
- Insomnia
- curl
- Swagger/OpenAPI documentation

## Deployment

### Frontend Deployment
- Build command: `npm run build`
- Output directory: `dist/`
- Environment variables: Set `VITE_API_BASE_URL` for production

### Backend Deployment
- Java 21 with Spring Boot 3.x
- Spring Cloud for microservices
- MySQL database
- AWS infrastructure
- Docker containerization
- CI/CD pipeline with DevOps tools
