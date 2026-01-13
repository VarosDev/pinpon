import type { ReactNode } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { LayoutDashboard, Truck, Building2, Users, ArrowLeft } from 'lucide-react';

interface AdminLayoutProps {
    children: ReactNode;
}

export function AdminLayout({ children }: AdminLayoutProps) {
    const navigate = useNavigate();

    const navItems = [
        { path: '/qg/admin', label: 'Dashboard', icon: LayoutDashboard, end: true },
        { path: '/qg/admin/vehicules', label: 'Véhicules', icon: Truck },
        { path: '/qg/admin/casernes', label: 'Casernes', icon: Building2 },
        { path: '/qg/admin/brigades', label: 'Brigades', icon: Users },
    ];

    return (
        <div className="flex min-h-screen bg-slate-900 text-slate-200">
            {/* Sidebar */}
            <aside className="w-64 border-r border-slate-800 bg-slate-900/50 flex flex-col fixed h-full">
                <div className="h-16 flex items-center px-6 border-b border-slate-800">
                    <span className="font-bold text-lg tracking-tight">Admin Console</span>
                </div>

                <nav className="flex-1 p-4 space-y-1">
                    {navItems.map((item) => (
                        <NavLink
                            key={item.path}
                            to={item.path}
                            end={item.end}
                            className={({ isActive }) =>
                                `flex items-center gap-3 px-3 py-2 rounded-lg transition-colors ${isActive
                                    ? 'bg-indigo-600 text-white'
                                    : 'hover:bg-slate-800 text-slate-400 hover:text-white'
                                }`
                            }
                        >
                            <item.icon className="h-5 w-5" />
                            <span className="font-medium">{item.label}</span>
                        </NavLink>
                    ))}
                </nav>

                <div className="p-4 border-t border-slate-800">
                    <button
                        onClick={() => navigate('/qg')}
                        className="flex items-center gap-2 text-slate-400 hover:text-white transition-colors w-full px-3 py-2 rounded-lg hover:bg-slate-800"
                    >
                        <ArrowLeft className="h-5 w-5" />
                        <span>Retour au QG</span>
                    </button>
                </div>
            </aside>

            {/* Main Content */}
            <main className="flex-1 ml-64 p-8">
                <div className="max-w-7xl mx-auto">
                    {children}
                </div>
            </main>
        </div>
    );
}
