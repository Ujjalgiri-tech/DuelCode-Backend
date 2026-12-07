import { Navigate } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";

export function ProtectedRoute({ children }) {
  const { user, loading, isAuthenticated } = useAuth();
  if (loading) return null;
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

export function RoleRoute({ children, role = "ROLE_ADMIN" }) {
  const { user, loading } = useAuth();
  if (loading) return null;
  if (!user || !user.roles || !user.roles.includes(role)) return null;
  return <>{children}</>;
}

export function AuthOnlyRoute({ children }) {
  const { loading, isAuthenticated } = useAuth();
  if (loading) return null;
  if (isAuthenticated) return <Navigate to="/dashboard" replace />;
  return <>{children}</>;
}
