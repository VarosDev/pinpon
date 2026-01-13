import { useState, useEffect, useMemo } from 'react';
import { useKeycloak } from '@react-keycloak/web';
import { DashboardLayout } from '@/components/DashboardLayout';
import { api, type Incident, type Vehicle } from '@/services/api';
import { Loader2, TrendingUp, Activity, Truck, AlertTriangle, PieChart as PieChartIcon, BarChart3, Clock } from 'lucide-react';
import {
    BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer,
    PieChart, Pie, Cell, AreaChart, Area
} from 'recharts';

// Custom colors for charts
const COLORS = ['#6366f1', '#8b5cf6', '#ec4899', '#f43f5e', '#f97316', '#eab308', '#22c55e', '#06b6d4'];

interface Intervention {
    id_intervention: number;
    heure_debut: string;
    heure_fin: string | null;
    statut: string;
}

export function StatisticsPage() {
    const { keycloak } = useKeycloak();
    const [incidents, setIncidents] = useState<Incident[] | null>(null);
    const [vehicles, setVehicles] = useState<Vehicle[] | null>(null);
    const [interventions, setInterventions] = useState<Intervention[] | null>(null);
    const [isLoading, setIsLoading] = useState(true);

    useEffect(() => {
        const fetchData = async () => {
            if (!keycloak.token) return;
            try {
                const [incidentsData, vehiclesData, interventionsData] = await Promise.all([
                    api.fetchIncidents(keycloak.token),
                    api.fetchVehicles(keycloak.token),
                    api.fetchInterventions(keycloak.token)
                ]);
                setIncidents(incidentsData);
                setVehicles(vehiclesData);
                setInterventions(interventionsData);
            } catch (error) {
                console.error("Failed to fetch stats data", error);
            } finally {
                setIsLoading(false);
            }
        };
        if (keycloak.authenticated) fetchData();
    }, [keycloak.authenticated, keycloak.token]);

    // --- Calculations ---

    const stats = useMemo(() => {
        if (!incidents || !vehicles) return null;

        const totalIncidents = incidents.length;
        const activeIncidents = incidents.filter(i => i.statut !== 'Terminé').length;
        const newAlertsCount = incidents.filter(i => i.statut === 'En attente').length;
        const completedIncidents = incidents.filter(i => i.statut === 'Terminé').length;

        const availableVehicles = vehicles.filter(v => v.statut === 'Disponible').length;
        const totalVehicles = vehicles.length;
        const vehicleAvailabilityRate = totalVehicles > 0 ? Math.round((availableVehicles / totalVehicles) * 100) : 0;

        // Average Duration Calculation
        let averageDuration = "N/A";
        if (interventions) {
            const completedInterventions = interventions.filter(i => i.heure_debut && i.heure_fin);
            if (completedInterventions.length > 0) {
                const totalDurationMs = completedInterventions.reduce((acc, curr) => {
                    const start = new Date(curr.heure_debut).getTime();
                    const end = new Date(curr.heure_fin!).getTime();
                    return acc + (end - start);
                }, 0);
                const avgMs = totalDurationMs / completedInterventions.length;
                const minutes = Math.floor(avgMs / 60000);
                const seconds = Math.floor((avgMs % 60000) / 1000);
                averageDuration = `${minutes}m ${seconds}s`;
            } else {
                // If no completed interventions, estimate based on active ones? No, better stick to N/A or 0
                averageDuration = "0m";
            }
        }


        // Incidents by Type (extracting type from description roughly)
        // Description format is often "[TYPE] Description" or just text.
        // We'll try to group by the tag in brackets if present, e.g. [SAP], [INC]
        const typeCount: Record<string, number> = {};
        incidents.forEach(i => {
            const match = i.description.match(/^\[(.*?)\]/);
            const type = match ? match[1] : 'AUTRE';
            typeCount[type] = (typeCount[type] || 0) + 1;
        });
        const dataByType = Object.entries(typeCount)
            .map(([name, value]) => ({ name, value }))
            .sort((a, b) => b.value - a.value);

        // Incidents by Status
        const statusCount: Record<string, number> = {};
        incidents.forEach(i => {
            statusCount[i.statut] = (statusCount[i.statut] || 0) + 1;
        });
        const dataByStatus = Object.entries(statusCount).map(([name, value]) => ({ name, value }));

        // Hourly Activity (last 24h or based on all data?)
        // Let's do incidents per hour of day (0-23) based on all history
        const hourCount = new Array(24).fill(0);
        incidents.forEach(i => {
            const h = new Date(i.heure_appel).getHours();
            if (!isNaN(h)) hourCount[h]++;
        });
        const dataByHour = hourCount.map((count, hour) => ({
            hour: `${hour}h`,
            count
        }));

        return {
            totalIncidents,
            activeIncidents,
            newAlertsCount,
            completedIncidents,
            vehicleAvailabilityRate,
            availableVehiclesCount: availableVehicles,
            averageDuration,
            dataByType,
            dataByStatus,
            dataByHour
        };
    }, [incidents, vehicles, interventions]);

    if (isLoading) {
        return (
            <DashboardLayout showBottomBar={false}>
                <div className="flex h-full items-center justify-center">
                    <Loader2 className="h-10 w-10 animate-spin text-indigo-500" />
                </div>
            </DashboardLayout>
        );
    }

    return (
        <DashboardLayout
            showBottomBar={false}
            availableVehiclesCount={stats?.availableVehiclesCount}
            ongoingIncidentsCount={stats?.activeIncidents}
            newAlertsCount={stats?.newAlertsCount}
            averageResponseTime={stats?.averageDuration}
        >
            <div className="flex flex-col h-full gap-6 overflow-y-auto custom-scrollbar pb-20">

                {/* Header */}
                <div className="flex items-center justify-between">
                    <div>
                        <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-3">
                            <TrendingUp className="h-8 w-8 text-indigo-500" />
                            Statistiques Opérationnelles
                        </h1>
                        <p className="text-slate-400 text-sm mt-1">Analyse temps réel de l'activité du SDMIS</p>
                    </div>
                    <div className="text-right text-xs text-slate-500 font-mono bg-slate-800/50 px-3 py-1.5 rounded-lg border border-slate-700/50">
                        Données actualisées
                    </div>
                </div>

                {/* KPI Cards */}
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
                    <div className="bg-slate-800/50 border border-slate-700/50 rounded-xl p-5 backdrop-blur-sm shadow-lg hover:bg-slate-800/70 transition-colors group">
                        <div className="flex justify-between items-start mb-4">
                            <div className="p-2 bg-indigo-500/10 rounded-lg text-indigo-500 group-hover:scale-110 transition-transform">
                                <Activity size={20} />
                            </div>
                            <span className="text-xs font-bold px-2 py-1 rounded-full bg-indigo-500/10 text-indigo-400">+12%</span>
                        </div>
                        <div className="text-3xl font-bold text-white mb-1">{stats?.totalIncidents}</div>
                        <div className="text-xs text-slate-400">Interventions totales</div>
                    </div>

                    <div className="bg-slate-800/50 border border-slate-700/50 rounded-xl p-5 backdrop-blur-sm shadow-lg hover:bg-slate-800/70 transition-colors group">
                        <div className="flex justify-between items-start mb-4">
                            <div className="p-2 bg-emerald-500/10 rounded-lg text-emerald-500 group-hover:scale-110 transition-transform">
                                <Truck size={20} />
                            </div>
                            <span className="text-xs font-bold px-2 py-1 rounded-full bg-slate-700 text-slate-300">Flotte</span>
                        </div>
                        <div className="text-3xl font-bold text-white mb-1">{stats?.vehicleAvailabilityRate}%</div>
                        <div className="text-xs text-slate-400">Disponibilité véhicules</div>
                    </div>

                    <div className="bg-slate-800/50 border border-slate-700/50 rounded-xl p-5 backdrop-blur-sm shadow-lg hover:bg-slate-800/70 transition-colors group">
                        <div className="flex justify-between items-start mb-4">
                            <div className="p-2 bg-amber-500/10 rounded-lg text-amber-500 group-hover:scale-110 transition-transform">
                                <AlertTriangle size={20} />
                            </div>
                            <span className="text-xs font-bold px-2 py-1 rounded-full bg-amber-500/10 text-amber-500">{stats?.activeIncidents}</span>
                        </div>
                        <div className="text-3xl font-bold text-white mb-1">En cours</div>
                        <div className="text-xs text-slate-400">Interventions actives</div>
                    </div>

                    <div className="bg-slate-800/50 border border-slate-700/50 rounded-xl p-5 backdrop-blur-sm shadow-lg hover:bg-slate-800/70 transition-colors group">
                        <div className="flex justify-between items-start mb-4">
                            <div className="p-2 bg-blue-500/10 rounded-lg text-blue-500 group-hover:scale-110 transition-transform">
                                <Clock size={20} />
                            </div>
                        </div>
                        <div className="text-3xl font-bold text-white mb-1">{stats?.averageDuration}</div>
                        <div className="text-xs text-slate-400">Durée moyenne</div>
                    </div>
                </div>

                {/* Charts Area */}
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 flex-1 min-h-0">

                    {/* Types of Incidents */}
                    <div className="bg-slate-800/50 border border-slate-700/50 rounded-xl p-6 shadow-xl backdrop-blur-sm flex flex-col">
                        <div className="flex items-center gap-2 mb-6">
                            <PieChartIcon className="text-indigo-400 h-5 w-5" />
                            <h3 className="font-semibold text-slate-200">Typologie des interventions</h3>
                        </div>
                        <div className="flex-1 w-full min-h-[300px]">
                            <ResponsiveContainer width="100%" height="100%">
                                <PieChart>
                                    <Pie
                                        data={stats?.dataByType}
                                        cx="50%"
                                        cy="50%"
                                        innerRadius={60}
                                        outerRadius={80}
                                        paddingAngle={5}
                                        dataKey="value"
                                    >
                                        {stats?.dataByType.map((entry, index) => (
                                            <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} />
                                        ))}
                                    </Pie>
                                    <Tooltip
                                        contentStyle={{ backgroundColor: '#1e293b', borderColor: '#334155', color: '#f8fafc' }}
                                        itemStyle={{ color: '#f8fafc' }}
                                    />
                                    <Legend />
                                </PieChart>
                            </ResponsiveContainer>
                        </div>
                    </div>

                    {/* Hourly Activity */}
                    <div className="bg-slate-800/50 border border-slate-700/50 rounded-xl p-6 shadow-xl backdrop-blur-sm flex flex-col">
                        <div className="flex items-center gap-2 mb-6">
                            <BarChart3 className="text-emerald-400 h-5 w-5" />
                            <h3 className="font-semibold text-slate-200">Activité par heure (Global)</h3>
                        </div>
                        <div className="flex-1 w-full min-h-[300px]">
                            <ResponsiveContainer width="100%" height="100%">
                                <AreaChart
                                    data={stats?.dataByHour}
                                    margin={{ top: 10, right: 30, left: 0, bottom: 0 }}
                                >
                                    <defs>
                                        <linearGradient id="colorCount" x1="0" y1="0" x2="0" y2="1">
                                            <stop offset="5%" stopColor="#8b5cf6" stopOpacity={0.8} />
                                            <stop offset="95%" stopColor="#8b5cf6" stopOpacity={0} />
                                        </linearGradient>
                                    </defs>
                                    <CartesianGrid strokeDasharray="3 3" stroke="#334155" vertical={false} />
                                    <XAxis dataKey="hour" stroke="#94a3b8" tickLine={false} axisLine={false} />
                                    <YAxis stroke="#94a3b8" tickLine={false} axisLine={false} />
                                    <Tooltip
                                        contentStyle={{ backgroundColor: '#1e293b', borderColor: '#334155', color: '#f8fafc' }}
                                    />
                                    <Area type="monotone" dataKey="count" stroke="#8b5cf6" fillOpacity={1} fill="url(#colorCount)" />
                                </AreaChart>
                            </ResponsiveContainer>
                        </div>
                    </div>

                </div>
            </div>
        </DashboardLayout>
    );
}
