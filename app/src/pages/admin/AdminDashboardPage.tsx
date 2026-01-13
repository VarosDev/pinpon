import { AdminLayout } from '../../components/admin/AdminLayout';
import { Truck, Building2, Users, AlertTriangle } from 'lucide-react';
import { useNavigate } from 'react-router-dom';

export function AdminDashboardPage() {
    const navigate = useNavigate();

    const stats = [
        { label: 'Gérer les Véhicules', count: 'Inventaire', icon: Truck, color: 'text-blue-500', bg: 'bg-blue-500/10', path: '/qg/admin/vehicules' },
        { label: 'Gérer les Casernes', count: 'Infrastructures', icon: Building2, color: 'text-indigo-500', bg: 'bg-indigo-500/10', path: '/qg/admin/casernes' },
        { label: 'Gérer les Brigades', count: 'Équipes', icon: Users, color: 'text-emerald-500', bg: 'bg-emerald-500/10', path: '/qg/admin/brigades' },
    ];

    return (
        <AdminLayout>
            <div className="space-y-8">
                <div>
                    <h1 className="text-2xl font-bold text-slate-200">Administration QG</h1>
                    <p className="text-slate-400 mt-1">Gérez les ressources et les configurations du système.</p>
                </div>

                <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                    {stats.map((stat) => (
                        <div
                            key={stat.label}
                            onClick={() => navigate(stat.path)}
                            className="bg-slate-900 border border-slate-800 rounded-xl p-6 cursor-pointer hover:border-indigo-500/50 hover:shadow-lg transition-all"
                        >
                            <div className="flex items-center gap-4">
                                <div className={`p-3 rounded-lg ${stat.bg}`}>
                                    <stat.icon className={`h-6 w-6 ${stat.color}`} />
                                </div>
                                <div>
                                    <p className="text-sm font-medium text-slate-500">{stat.label}</p>
                                    <p className="text-lg font-semibold text-slate-200">{stat.count}</p>
                                </div>
                            </div>
                        </div>
                    ))}
                </div>

                {/* Example of a quick info section */}
                <div className="bg-slate-900/50 border border-slate-800 rounded-xl p-6">
                    <div className="flex items-center gap-3 mb-4">
                        <AlertTriangle className="h-5 w-5 text-yellow-500" />
                        <h2 className="text-lg font-semibold text-slate-200">État du système</h2>
                    </div>
                    <p className="text-slate-400">
                        Système opérationnel. Utilisez le menu latéral pour accéder aux différentes sections d'administration.
                        Toute modification sera immédiatement répercutée sur les tableaux de bord opérationnels.
                    </p>
                </div>
            </div>
        </AdminLayout>
    );
}
