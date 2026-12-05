import { BrowserRouter } from 'react-router-dom'
import { Provider } from 'react-redux'
import { ToastContainer } from 'react-toastify'
import 'react-toastify/dist/ReactToastify.css'
import { store } from './store'
import AppRoutes from './routes/AppRoutes'
import { ThemeProvider } from './contexts/ThemeContext.jsx'
import ErrorBoundary from './components/common/ErrorBoundary'

function App() {
  return (
    <Provider store={store}>
      <ThemeProvider>
        <ErrorBoundary>
          <BrowserRouter>
            <div className="min-h-screen bg-background">
              <AppRoutes />
              <ToastContainer
                position="top-right"
                autoClose={5000}
                hideProgressBar={false}
                newestOnTop={false}
                closeOnClick
                rtl={false}
                pauseOnFocusLoss
                draggable
                pauseOnHover
              />
            </div>
          </BrowserRouter>
        </ErrorBoundary>
      </ThemeProvider>
    </Provider>
  )
}

export default App
