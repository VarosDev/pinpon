import { useKeycloak } from '@react-keycloak/web';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { Loader2 } from 'lucide-react';

interface PrivateRouteProps {
    roles?: string[];
}

export function PrivateRoute({ roles = [] }: PrivateRouteProps) {
    const { keycloak, initialized } = useKeycloak();
    const location = useLocation();

    if (!initialized) {
        return (
            <div className="flex min-h-screen items-center justify-center bg-[#0F172A]">
                <Loader2 className="h-10 w-10 animate-spin text-indigo-500" />
            </div>
        );
    }

    if (!keycloak.authenticated) {
        return <Navigate to="/" state={{ from: location }} replace />;
    }

    const hasRole = roles.length === 0 || roles.some(role => keycloak.hasResourceRole(role));

    if (!hasRole) {
        return <Navigate to="/unauthorized" replace />;
    }

    return <Outlet />;
}
