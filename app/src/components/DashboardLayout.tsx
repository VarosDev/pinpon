import type { ReactNode } from "react";
import { LogOut, Flame, Plus, Search, User } from "lucide-react";
import { useKeycloak } from "@react-keycloak/web";
import { useNavigate } from "react-router-dom";

interface DashboardLayoutProps {
    children: ReactNode;
    availableVehiclesCount?: number;
    newAlertsCount?: number;
    ongoingIncidentsCount?: number;
    onNewIncidentClick?: () => void;
    showBottomBar?: boolean;
    averageResponseTime?: string;
}

export function DashboardLayout({
    children,
    availableVehiclesCount,
    newAlertsCount,
    ongoingIncidentsCount,
    onNewIncidentClick,
    showBottomBar = true,
    averageResponseTime
}: DashboardLayoutProps) {
    const { keycloak } = useKeycloak();
    const navigate = useNavigate();

    return (
        <div className="min-h-screen bg-[#0F172A] text-slate-200 font-sans selection:bg-indigo-500/30">
            {/* Top Navigation / Header */}
            <header className="fixed top-0 left-0 right-0 z-50 bg-[#0F172A]/90 backdrop-blur-md border-b border-slate-700/50 h-16 flex items-center justify-between px-6">
                <div
                    className="flex items-center gap-3 cursor-pointer hover:opacity-80 transition-opacity"
                    onClick={() => navigate('/qg')}
                >
                    <div className="h-8 w-8 rounded-lg bg-gradient-to-br from-indigo-500 to-purple-600 flex items-center justify-center shadow-lg shadow-indigo-500/20">
                        <Flame className="h-5 w-5 text-white" fill="currentColor" />
                    </div>
                    <span className="text-xl font-bold tracking-tight bg-gradient-to-r from-white to-slate-400 bg-clip-text text-transparent">
                        PinPon
                    </span>
                </div>

                {/* Dashboard Stats (Hidden on small screens) */}
                <div className="hidden md:flex items-center gap-8 text-xs font-medium text-slate-400">
                    <div className="flex items-center gap-2">
                        <span className="h-2 w-2 rounded-full bg-red-500 animate-pulse"></span>
                        <span className="text-slate-200">{newAlertsCount ?? "--"}</span> Nouvelles alertes
                    </div>
                    <div className="flex items-center gap-2">
                        <span className="h-2 w-2 rounded-full bg-yellow-500"></span>
                        <span className="text-slate-200">{ongoingIncidentsCount ?? "--"}</span> Incidents en cours
                    </div>
                    <div className="flex items-center gap-2">
                        <span className="h-2 w-2 rounded-full bg-emerald-500"></span>
                        <span className="text-slate-200">{availableVehiclesCount ?? "--"}</span> Véhicules disponibles
                    </div>
                    <div className="flex items-center gap-2">
                        <span className="h-2 w-2 rounded-full bg-blue-500"></span>
                        Délai moyen: <span className="text-slate-200">{averageResponseTime ?? "--"}</span>
                    </div>
                </div>

                <div className="flex items-center gap-4">
                    <div className="hidden sm:flex h-9 w-9 items-center justify-center rounded-full bg-slate-800 border border-slate-700 text-slate-400 hover:text-white cursor-pointer transition-colors">
                        <Search className="h-4 w-4" />
                    </div>

                    <div className="flex items-center gap-3 pl-4 border-l border-slate-700/50">
                        <div
                            className="text-right hidden sm:block cursor-pointer hover:opacity-80 transition-opacity"
                            onClick={() => {
                                if (keycloak.token) {
                                    navigator.clipboard.writeText(keycloak.token);
                                    alert("Token Keycloak copié dans le presse-papier !");
                                }
                            }}
                            title="Cliquez pour copier le token"
                        >
                            <div className="text-xs font-semibold text-white">
                                {keycloak.tokenParsed?.preferred_username || "Commandant"}
                            </div>
                            <div className="text-[10px] text-slate-500">Administrateur</div>
                        </div>
                        <div className="h-9 w-9 rounded-full bg-slate-800 border-2 border-slate-700 flex items-center justify-center text-slate-300">
                            <User className="h-5 w-5" />
                        </div>
                        <button
                            onClick={() => keycloak.logout()}
                            className="ml-2 text-slate-500 hover:text-red-400 transition-colors"
                            title="Déconnexion"
                        >
                            <LogOut className="h-5 w-5" />
                        </button>
                    </div>
                </div>
            </header>

            {/* Main Content Area */}
            <main className="pt-20 pb-24 px-4 sm:px-6 h-screen flex flex-col overflow-hidden">
                {children}
            </main>

            {/* Bottom Action Bar */}
            {showBottomBar && (
                <div className="fixed bottom-6 left-1/2 -translate-x-1/2 z-40 flex items-center gap-4">
                    <button
                        onClick={onNewIncidentClick}
                        className="flex items-center gap-2 bg-indigo-600 hover:bg-indigo-500 text-white px-5 py-2.5 rounded-xl text-sm font-semibold shadow-xl shadow-indigo-900/20 transition-all hover:scale-105 active:scale-95"
                    >
                        <Plus className="h-4 w-4" /> Nouvelle intervention
                    </button>
                    <div className="h-10 border-l border-slate-700/50 mx-2"></div>
                    <button className="bg-[#1E293B] hover:bg-slate-700 text-slate-300 border border-slate-700/50 px-5 py-2.5 rounded-xl text-sm font-medium transition-all hover:text-white">
                        Journal des événements
                    </button>
                    <button
                        onClick={() => navigate('/qg/stats')}
                        className="bg-[#1E293B] hover:bg-slate-700 text-slate-300 border border-slate-700/50 px-5 py-2.5 rounded-xl text-sm font-medium transition-all hover:text-white"
                    >
                        Statistiques
                    </button>
                </div>
            )}
        </div>
    );
}
