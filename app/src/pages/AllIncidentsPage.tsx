import { useState, useEffect } from 'react'
import { useKeycloak } from '@react-keycloak/web'
import { Loader2, ArrowLeft, MapPin, Clock, AlertTriangle, CheckCircle2, Flame, Droplets, Zap } from "lucide-react"
import { useNavigate } from 'react-router-dom'
import { DashboardLayout } from '@/components/DashboardLayout'
import { api, type Vehicle, type Incident } from '@/services/api'
import { IncidentDetails } from '@/components/IncidentDetails'

// Helper for status colors (duplicated for now, could be in utils)
const getStatusColor = (status: string) => {
    switch (status.toLowerCase()) {
        case "nouveau": return "bg-red-500/20 text-red-500 border-red-500/30";
        case "en cours": return "bg-amber-500/20 text-amber-500 border-amber-500/30";
        case "terminé": return "bg-emerald-500/20 text-emerald-500 border-emerald-500/30";
        case "en attente": return "bg-slate-500/20 text-slate-400 border-slate-500/30";
        default: return "bg-blue-500/20 text-blue-500 border-blue-500/30";
    }
};

const getTypeIcon = (description: string) => {
    const lower = description.toLowerCase();
    if (lower.includes("feu") || lower.includes("incendie")) return <Flame className="h-4 w-4 text-orange-400" />;
    if (lower.includes("eau") || lower.includes("inondation") || lower.includes("noyade")) return <Droplets className="h-4 w-4 text-blue-400" />;
    if (lower.includes("gaz") || lower.includes("fuite")) return <Zap className="h-4 w-4 text-yellow-400" />;
    return <AlertTriangle className="h-4 w-4 text-red-400" />;
}

export function AllIncidentsPage() {
    const { keycloak, initialized } = useKeycloak()
    const navigate = useNavigate()
    const [incidents, setIncidents] = useState<any>(null)
    const [isLoading, setIsLoading] = useState(false)
    const [error, setError] = useState<string | null>(null)

    // Dashboard stats state
    const [availableVehiclesCount, setAvailableVehiclesCount] = useState<number | undefined>(undefined)
    const [newAlertsCount, setNewAlertsCount] = useState<number | undefined>(undefined)
    const [ongoingIncidentsCount, setOngoingIncidentsCount] = useState<number | undefined>(undefined)

    // Details View State
    const [selectedIncident, setSelectedIncident] = useState<Incident | null>(null)
    const [vehicles, setVehicles] = useState<Vehicle[] | null>(null)

    const fetchStats = async () => {
        try {
            if (!keycloak.token) return;
            const [vehiclesData, newAlerts, ongoing] = await Promise.all([
                api.fetchVehicles(keycloak.token),
                api.fetchNewAlerts(keycloak.token),
                api.fetchOngoingAlerts(keycloak.token)
            ]);
            setVehicles(vehiclesData); // Store all vehicles for details view
            setAvailableVehiclesCount(vehiclesData.filter((v: any) => v.statut === 'Disponible').length)
            setNewAlertsCount(newAlerts.length)
            setOngoingIncidentsCount(ongoing.length)
        } catch (error) {
            console.error("Erreur lors de la récupération des stats:", error)
        }
    }

    const fetchIncidents = async () => {
        setIsLoading(true)
        setError(null)
        try {
            if (!keycloak.token) return;
            const data = await api.fetchIncidents(keycloak.token);
            // Sort: Most recent first
            data.sort((a: any, b: any) => new Date(b.heure_appel).getTime() - new Date(a.heure_appel).getTime());
            setIncidents(data)
        } catch (error: any) {
            setError(error.message || "Une erreur est survenue")
        } finally {
            setIsLoading(false)
        }
    }

    useEffect(() => {
        if (keycloak.authenticated) {
            fetchIncidents();
            fetchStats();
        }
    }, [keycloak.authenticated]);

    // WebSocket Connection
    useEffect(() => {
        if (!keycloak.authenticated) return;

        let ws: WebSocket;
        let reconnectTimeout: ReturnType<typeof setTimeout>;

        const connect = () => {
            ws = new WebSocket("ws://localhost:8000/ws");

            ws.onopen = () => {
                console.log("AllIncidentsPage: Connecté au serveur WebSocket");
            };

            ws.onmessage = (event) => {
                try {
                    const message = JSON.parse(event.data);
                    if (message.type === "UPDATE_INCIDENTS") {
                        fetchIncidents();
                        fetchStats();
                    }
                } catch (e) {
                    console.error("Erreur de traitement du message WS:", e);
                }
            };

            ws.onclose = () => {
                console.log("AllIncidentsPage: Déconnecté, reconnexion...");
                reconnectTimeout = setTimeout(connect, 3000);
            };
        };

        connect();

        return () => {
            if (ws) ws.close();
            if (reconnectTimeout) clearTimeout(reconnectTimeout);
        };
    }, [keycloak.authenticated]);

    if (!initialized) return null; // Or loader
    if (!keycloak.authenticated) {
        // Redirect to home if not authenticated (App will handle login view)
        navigate('/qg');
        return null;
    }

    return (
        <DashboardLayout
            availableVehiclesCount={availableVehiclesCount}
            newAlertsCount={newAlertsCount}
            ongoingIncidentsCount={ongoingIncidentsCount}
        >
            <div className="flex flex-col h-full gap-6">
                {!selectedIncident && (
                    <div className="flex items-center gap-4">
                        <button
                            onClick={() => navigate('/qg')}
                            className="p-2 rounded-lg bg-slate-800 border border-slate-700 hover:bg-slate-700 text-slate-300 transition-colors"
                        >
                            <ArrowLeft className="h-5 w-5" />
                        </button>
                        <div>
                            <h1 className="text-2xl font-bold text-white tracking-tight">Toutes les interventions</h1>
                            <p className="text-slate-400 text-sm">Vue détaillée de l'historique des incidents</p>
                        </div>
                    </div>
                )}

                <div className="bg-slate-800/50 border border-slate-700 rounded-2xl overflow-hidden flex-1 shadow-xl backdrop-blur-sm relative">
                    {selectedIncident ? (
                        <div className="absolute inset-0 p-4">
                            <IncidentDetails
                                incident={selectedIncident}
                                allVehicles={vehicles}
                                onClose={() => setSelectedIncident(null)}
                                onUpdate={() => {
                                    fetchIncidents();
                                    fetchStats();
                                }}
                            />
                        </div>
                    ) : isLoading ? (
                        <div className="flex items-center justify-center h-64">
                            <Loader2 className="h-8 w-8 animate-spin text-indigo-500" />
                        </div>
                    ) : error ? (
                        <div className="p-8 text-center text-red-400">
                            <AlertTriangle className="h-10 w-10 mx-auto mb-4 opacity-50" />
                            <p>{error}</p>
                        </div>
                    ) : !incidents || incidents.length === 0 ? (
                        <div className="p-12 text-center text-slate-400">
                            <CheckCircle2 className="h-12 w-12 mx-auto mb-4 opacity-20" />
                            <p className="text-lg">Aucun incident enregistré</p>
                        </div>
                    ) : (
                        <div className="overflow-auto h-full custom-scrollbar">
                            <table className="w-full text-left border-collapse">
                                <thead>
                                    <tr className="sticky top-0 z-10 bg-slate-900 border-b border-slate-700 text-slate-400 text-xs uppercase tracking-wider shadow-sm">
                                        <th className="p-4 font-semibold">Type / Description</th>
                                        <th className="p-4 font-semibold">Localisation</th>
                                        <th className="p-4 font-semibold">Date / Heure</th>
                                        <th className="p-4 font-semibold text-center">Statut</th>
                                        <th className="p-4 font-semibold text-right">Actions</th>
                                    </tr>
                                </thead>
                                <tbody className="divide-y divide-slate-700/30 text-slate-300 text-sm">
                                    {incidents.map((incident: any) => (
                                        <tr key={incident.id_incident} className="hover:bg-slate-700/20 transition-colors">
                                            <td className="p-4">
                                                <div className="flex items-center gap-3">
                                                    <div className="p-2 rounded-lg bg-slate-800 border border-slate-700">
                                                        {getTypeIcon(incident.description)}
                                                    </div>
                                                    <span className="font-medium text-white">{incident.description}</span>
                                                </div>
                                            </td>
                                            <td className="p-4">
                                                <div className="flex items-center gap-2 text-slate-400">
                                                    <MapPin className="h-3.5 w-3.5" />
                                                    {incident.adresse_sinistre}
                                                </div>
                                            </td>
                                            <td className="p-4">
                                                <div className="flex items-center gap-2 text-slate-400 font-mono text-xs">
                                                    <Clock className="h-3.5 w-3.5" />
                                                    {new Date(incident.heure_appel).toLocaleString('fr-FR')}
                                                </div>
                                            </td>
                                            <td className="p-4 text-center">
                                                <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium border ${getStatusColor(incident.statut)}`}>
                                                    {incident.statut}
                                                </span>
                                            </td>
                                            <td className="p-4 text-right">
                                                <button
                                                    onClick={() => setSelectedIncident(incident)}
                                                    className="text-xs font-medium text-indigo-400 hover:text-indigo-300 hover:underline"
                                                >
                                                    Détails
                                                </button>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            </div>
        </DashboardLayout>
    )
}
