import { Navigate } from 'react-router-dom';

/**
 * Protected Route component that requires authentication.
 * Redirects to /auth if no token is found in localStorage.
 */
export function ProtectedRoute({ children, requiredRole = null }) {
  const token = localStorage.getItem('token');
  const userRole = localStorage.getItem('role');

  // Redirect to login if not authenticated
  if (!token) {
    return <Navigate to="/auth" replace />;
  }

  // Redirect if role doesn't match (optional, remove if not needed)
  if (requiredRole && userRole !== requiredRole) {
    return <Navigate to="/auth" replace />;
  }

  // Render the protected component
  return children;
}
