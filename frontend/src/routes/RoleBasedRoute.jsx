import { Navigate } from 'react-router-dom'
import { useSelector } from 'react-redux'

const RoleBasedRoute = ({ children, allowedRoles }) => {
  const { user } = useSelector(state => state.auth)

  if (!user || !allowedRoles.includes(user.role)) {
    return <Navigate to="/unauthorized" replace />
  }

  return children
}

export default RoleBasedRoute
