# MyMart - Enterprise E-Commerce Application

A modern, production-ready e-commerce application built with React.js, featuring both customer-facing shopping experience and admin management portal.

## Features

### Customer Features
- 🛍️ Browse products by category
- 🔍 Advanced product search and filtering
- 🛒 Shopping cart with quantity management
- 💳 Multi-step checkout process
- 📦 Order tracking and history
- 👤 User profile management
- 📍 Address management
- 🔔 Notification center
- 🌙 Dark/Light mode support
- 📱 Fully responsive design

### Admin Features
- 📊 Dashboard with analytics and charts
- 📦 Product management (CRUD)
- 🏷️ Category management (CRUD)
- 📋 Order management
- 👥 Customer management
- 📈 Excel report generation
- ⚙️ System settings
- 🔒 Role-based access control

### Technical Features
- ⚡ Fast and optimized performance
- 🎨 Modern UI with Tailwind CSS
- 🔄 Redux state management
- ✅ Form validation with Yup
- 🚨 Error handling and boundaries
- 📱 Mobile-first responsive design
- 🌐 API integration ready
- 🔐 Authentication and authorization

## Technology Stack

- **Frontend**: React.js 19, Vite, Tailwind CSS, Material UI
- **State Management**: Redux Toolkit
- **Routing**: React Router DOM
- **Forms**: React Hook Form, Yup validation
- **Charts**: Recharts
- **Icons**: Lucide React
- **Notifications**: React Toastify
- **Tables**: TanStack React Table
- **Date Handling**: Day.js
- **Excel Export**: ExcelJS

## Prerequisites

- Node.js 18+ 
- npm or yarn
- Backend API (Java 21 Spring Boot) - optional for frontend development

## Installation

1. Clone the repository:
```bash
git clone <repository-url>
cd frontend
```

2. Install dependencies:
```bash
npm install
```

3. Copy environment variables:
```bash
cp .env.example .env
```

4. Configure environment variables in `.env`:
```env
VITE_API_BASE_URL=http://localhost:8080/api
```

5. Start development server:
```bash
npm run dev
```

The application will be available at `http://localhost:5173`

## Available Scripts

- `npm run dev` - Start development server
- `npm run build` - Build for production
- `npm run preview` - Preview production build
- `npm run lint` - Run ESLint

## Project Structure

```
src/
├── assets/          # Static assets
├── components/      # Reusable components
│   ├── common/      # Common UI components (Modal, ConfirmDialog, etc.)
│   └── layout/      # Layout components (Header, Footer, etc.)
├── contexts/        # React contexts (ThemeContext)
├── hooks/           # Custom React hooks (useCartPersistence)
├── layouts/         # Page layouts
├── pages/           # Page components
│   ├── customer/    # Customer pages
│   ├── admin/       # Admin pages
│   ├── auth/        # Authentication pages
│   └── errors/      # Error pages
├── routes/          # Route configuration
├── services/        # API services
│   └── api/         # API service modules
├── store/           # Redux store
│   └── slices/      # Redux slices
├── utils/           # Utility functions
├── data/            # Mock data
└── App.jsx          # Main application component
```

## Demo Credentials

### Customer Account
- **Email**: john.doe@example.com
- **Password**: password123

### Admin Account
- **Email**: admin@mymart.com
- **Password**: password123

## API Integration

The application is designed to work with a Java 21 Spring Boot backend. See `API_INTEGRATION.md` for detailed API documentation.

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `VITE_API_BASE_URL` | Backend API base URL | `http://localhost:8080/api` |
| `VITE_APP_NAME` | Application name | `MyMart` |
| `VITE_ENABLE_NOTIFICATIONS` | Enable notifications | `true` |
| `VITE_ENABLE_PAYMENTS` | Enable payments | `true` |

## Development

### Adding New Features

1. Create feature module in `src/features/`
2. Add Redux slice in `src/store/slices/`
3. Create API service in `src/services/api/`
4. Add routes in `src/routes/AppRoutes.jsx`
5. Create page components in `src/pages/`

### Styling

The application uses Tailwind CSS with custom theme configuration. Custom colors and components are defined in:
- `tailwind.config.js` - Theme configuration
- `src/index.css` - Custom component classes

### State Management

Redux Toolkit is used for global state management. Slices are organized by feature:
- `authSlice` - Authentication state
- `cartSlice` - Shopping cart state
- `productsSlice` - Products state
- `categoriesSlice` - Categories state
- `ordersSlice` - Orders state
- `addressesSlice` - Addresses state
- `notificationsSlice` - Notifications state

## Testing

Currently using mock data for frontend development. Backend integration is ready for production deployment.

## Deployment

### Build for Production
```bash
npm run build
```

### Deploy to Static Hosting
The built application can be deployed to any static hosting service (Netlify, Vercel, AWS S3, etc.).

### Environment Configuration
Set the appropriate `VITE_API_BASE_URL` for your production backend.

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Test thoroughly
5. Submit a pull request

## License

This project is licensed under the MIT License.

## Support

For support and questions, please contact the development team or create an issue in the repository.

## Roadmap

- [ ] Payment gateway integration
- [ ] Real-time notifications (WebSocket)
- [ ] Email/WhatsApp notifications
- [ ] Advanced search with Elasticsearch
- [ ] Product reviews and ratings
- [ ] Wishlist functionality
- [ ] Coupon management
- [ ] Inventory management
- [ ] Multi-language support
- [ ] Progressive Web App (PWA)

