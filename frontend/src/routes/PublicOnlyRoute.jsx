import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import LoadingSpinner from '../components/LoadingSpinner';

export default function PublicOnlyRoute() {
  const { isAuthenticated, user, initializing } = useAuth();

  if (initializing) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#E8DCC4] kn-grain-pattern">
        <LoadingSpinner label="Loading..." />
      </div>
    );
  }

  if (isAuthenticated) {
    const target = user?.role === 'ADMIN' ? '/admin/dashboard' : '/farmer/dashboard';
    return <Navigate to={target} replace />;
  }

  return <Outlet />;
}
