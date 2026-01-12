import { useState, useEffect } from 'react'
import { useKeycloak } from '@react-keycloak/web'
import { Loader2, AlertTriangle, MapPin, Navigation, Siren, Activity, Clock, Crosshair, Truck } from "lucide-react"
import { useNavigate } from 'react-router-dom'
import { TerrainMap } from '@/components/TerrainMap'
import { api, type Incident } from '@/services/api'

export function TerrainDashboardPage() {
    const { keycloak, initialized } = useKeycloak()
    const navigate = useNavigate()
    const [vehiculeId, setVehiculeId] = useState<number | null>(null)
    const [assignments, setAssignments] = useState<unknown[]>([])
    const [currentIncident, setCurrentIncident] = useState<Incident | null>(null)
    const [currentInterventionId, setCurrentInterventionId] = useState<number | null>(null)
    const [isLoading, setIsLoading] = useState(false)
    const [error, setError] = useState<string | null>(null)

    useEffect(() => {
        if (!initialized) return;
        if (!keycloak.authenticated) {
            keycloak.login();
            return;
        }

        const storedId = localStorage.getItem('pinpon_terrain_vehicule_id');
        if (!storedId) {
            navigate('/terrain');
            return;
        }
        setVehiculeId(parseInt(storedId));
    }, [initialized, keycloak, navigate]);

    useEffect(() => {
        const fetchData = async () => {
            if (!keycloak.token || !vehiculeId) return;

            setIsLoading(true);
            try {
                // 1. Get assignments for this vehicle
                const assignmentData = await api.fetchVehicleInterventions(keycloak.token, vehiculeId);
                setAssignments(assignmentData);

                // 2. Resolve active intervention
                if (assignmentData && assignmentData.length > 0) {
                    let activeAssignment = null;

                    // Iterate through assignments to find one that is active (not Terminé)
                    for (const assignment of assignmentData) {
                        try {
                            const intervention = await api.fetchIntervention(keycloak.token, assignment.id_intervention);

                            // Check if intervention is active (e.g., NOT Terminé and NOT Annulé)
                            if (intervention && intervention.statut !== 'Terminé' && intervention.statut !== 'Annulé') {
                                activeAssignment = intervention;
                                break; // Found the active one
                            }
                        } catch (e) {
                            console.warn(`Failed to fetch intervention ${assignment.id_intervention}`, e);
                        }
                    }

                    if (activeAssignment) {
                        // Found active intervention, now get the incident
                        setCurrentInterventionId(activeAssignment.id_intervention);
                        const incidents = await api.fetchIncidents(keycloak.token);

                        const incident = incidents.find((i: Incident) => i.id_incident === activeAssignment.id_incident);
                        setCurrentIncident(incident || null);
                    } else {
                        setCurrentInterventionId(null);
                        setCurrentIncident(null);
                    }
                } else {
                    setCurrentInterventionId(null);
                    setCurrentIncident(null);
                }
            } catch (err: unknown) {
                console.error(err);
                setError("Impossible de charger les données opérationnelles.");
            } finally {
                setIsLoading(false);
            }
        };

        fetchData();

        // WebSocket Connection
        let ws: WebSocket;
        let reconnectTimeout: ReturnType<typeof setTimeout>;

        const connect = () => {
            ws = new WebSocket("ws://localhost:8000/ws");

            ws.onopen = () => {
                console.log("TerrainDashboard: Connecté au serveur WebSocket");
            };

            ws.onmessage = (event) => {
                try {
                    const message = JSON.parse(event.data);
                    if (message.type === "UPDATE_INCIDENTS" || message.type === "UPDATE_VEHICLES") {
                        console.log("TerrainDashboard: Mise à jour reçue", message.type);
                        fetchData();

                        // Also force refresh vehicle count if we have an active intervention
                        if (currentInterventionId) {
                            api.fetchVehiclesOnIncident(keycloak.token!, currentInterventionId)
                                .then(data => setVehicleCount(data ? data.length : 0))
                                .catch(console.error)
                        }
                    }
                } catch (e) {
                    console.error("Erreur de traitement du message WS:", e);
                }
            };

            ws.onclose = () => {
                console.log("TerrainDashboard: Déconnecté, reconnexion...");
                reconnectTimeout = setTimeout(connect, 3000);
            };
        };

        connect();

        return () => {
            if (ws) ws.close();
            if (reconnectTimeout) clearTimeout(reconnectTimeout);
        };
    }, [keycloak.token, vehiculeId, currentInterventionId]);


    const [vehicleCount, setVehicleCount] = useState<number>(0)

    useEffect(() => {
        if (currentInterventionId && keycloak.token) {
            api.fetchVehiclesOnIncident(keycloak.token, currentInterventionId)
                .then(data => setVehicleCount(data ? data.length : 0))
                .catch(console.error)
        } else {
            setVehicleCount(0);
        }
    }, [currentInterventionId, keycloak.token])

    if (!initialized || !keycloak.authenticated) return null;

    if (isLoading && !currentIncident && assignments.length === 0) {
        return (
            <div className="min-h-screen bg-[#0F172A] flex items-center justify-center text-white">
                <Loader2 className="animate-spin h-8 w-8" />
            </div>
        )
    }

    if (error) {
        return (
            <div className="min-h-screen bg-[#0F172A] flex items-center justify-center text-white p-6 text-center">
                <div>
                    <AlertTriangle className="h-12 w-12 text-red-500 mx-auto mb-4" />
                    <p className="text-xl font-bold">{error}</p>
                    <button onClick={() => window.location.reload()} className="mt-4 text-sm text-indigo-400 underline">Réessayer</button>
                </div>
            </div>
        )
    }

    return (
        <div className="min-h-screen bg-[#0F172A] flex flex-col">
            {/* Top Bar */}
            <header className="bg-slate-900 border-b border-slate-700 p-4 flex items-center justify-between sticky top-0 z-50">
                <div className="flex items-center gap-3">
                    <div className="h-10 w-10 rounded-lg bg-indigo-600 flex items-center justify-center shadow-lg shadow-indigo-500/20">
                        <Siren className="h-6 w-6 text-white" />
                    </div>
                    <div>
                        <h1 className="font-bold text-white leading-tight">Véhicule #{vehiculeId}</h1>
                        <p className="text-xs text-slate-400 font-medium tracking-wide">MODE TERRAIN</p>
                    </div>
                </div>
                <button
                    onClick={() => {
                        localStorage.removeItem('pinpon_terrain_vehicule_id');
                        navigate('/terrain');
                    }}
                    className="text-xs text-slate-500 hover:text-slate-300 underline"
                >
                    Changer
                </button>
            </header>

            {/* Main Content */}
            <main className="flex-1 p-4 flex flex-col gap-4">
                {currentIncident ? (
                    <>
                        <div className="bg-slate-800/80 backdrop-blur border border-slate-700 rounded-2xl p-5 shadow-xl">
                            {/* Header Status */}
                            <div className="flex items-start justify-between mb-4">
                                <div>
                                    <div className="flex items-center gap-2 mb-1">
                                        <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-bold bg-red-500/10 text-red-500 uppercase tracking-wide animate-pulse">
                                            <Activity className="w-3 h-3 mr-1" />
                                            Intervention en cours
                                        </span>
                                        <span className="text-xs text-slate-500 font-mono">#{currentIncident.id_incident}</span>
                                    </div>
                                    <h2 className="text-xl font-bold text-white leading-snug">{currentIncident.description}</h2>
                                </div>
                            </div>

                            {/* Details Grid */}
                            <div className="grid grid-cols-2 gap-3">
                                {/* Address */}
                                <div className="col-span-2 bg-slate-900/50 p-3 rounded-xl border border-slate-700/50 flex items-start gap-3">
                                    <MapPin className="h-5 w-5 text-indigo-400 shrink-0 mt-0.5" />
                                    <div>
                                        <p className="text-xs text-slate-400 font-medium uppercase mb-0.5">Adresse</p>
                                        <p className="text-sm font-medium text-slate-200">{currentIncident.adresse_sinistre}</p>
                                    </div>
                                </div>

                                {/* Heure */}
                                <div className="bg-slate-900/50 p-3 rounded-xl border border-slate-700/50 flex items-center gap-3">
                                    <div className="h-8 w-8 rounded-lg bg-orange-500/10 flex items-center justify-center shrink-0">
                                        <Clock className="h-4 w-4 text-orange-500" />
                                    </div>
                                    <div>
                                        <p className="text-xs text-slate-400 font-medium uppercase">Alon</p>
                                        <p className="text-sm font-bold text-slate-200">
                                            {new Date(currentIncident.heure_appel).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })}
                                        </p>
                                    </div>
                                </div>

                                {/* Vehicles Count */}
                                <div className="bg-slate-900/50 p-3 rounded-xl border border-slate-700/50 flex items-center gap-3">
                                    <div className="h-8 w-8 rounded-lg bg-blue-500/10 flex items-center justify-center shrink-0">
                                        <Truck className="h-4 w-4 text-blue-500" />
                                    </div>
                                    <div>
                                        <p className="text-xs text-slate-400 font-medium uppercase">Moyens</p>
                                        <p className="text-sm font-bold text-slate-200">{vehicleCount} Engins</p>
                                    </div>
                                </div>

                                {/* GPS */}
                                <div className="col-span-2 bg-slate-900/50 p-3 rounded-xl border border-slate-700/50 flex items-center gap-3"
                                    onClick={() => {
                                        navigator.clipboard.writeText(`${currentIncident.latitude}, ${currentIncident.longitude}`);
                                        // Could add toast here
                                    }}
                                >
                                    <div className="h-8 w-8 rounded-lg bg-emerald-500/10 flex items-center justify-center shrink-0">
                                        <Crosshair className="h-4 w-4 text-emerald-500" />
                                    </div>
                                    <div className="flex-1">
                                        <p className="text-xs text-slate-400 font-medium uppercase">Coordonnées GPS</p>
                                        <p className="text-sm font-mono text-slate-300 truncate">
                                            {currentIncident.latitude ? `${currentIncident.latitude?.toFixed(6)}, ${currentIncident.longitude?.toFixed(6)}` : "Non disponibles"}
                                        </p>
                                    </div>
                                    <span className="text-xs text-slate-600 bg-slate-800 px-2 py-1 rounded border border-slate-700">Copier</span>
                                </div>
                            </div>
                        </div>

                        <div className="flex-1 rounded-2xl overflow-hidden border border-slate-700 shadow-2xl relative min-h-[400px]">
                            {/* Reusing Map component - passing only current incident to focus on it */}
                            <TerrainMap incident={currentIncident} />

                            {/* Action Panel - Floating Bottom Bar */}
                            <div className="absolute bottom-6 left-6 right-6 z-[400] flex gap-4">
                                <div className="flex-1 bg-slate-900/90 backdrop-blur border border-slate-700 p-2 rounded-2xl flex items-center justify-between gap-2 shadow-xl">
                                    <button
                                        onClick={async () => {
                                            if (!keycloak.token) return;
                                            try {
                                                await api.updateIncident(keycloak.token, currentIncident.id_incident, { statut: "Sur les lieux" });
                                                // Optimistic update or wait for polling
                                            } catch (e) {
                                                console.error(e);
                                                alert("Erreur lors de la mise à jour du statut");
                                            }
                                        }}
                                        className="flex-1 bg-blue-600 hover:bg-blue-500 text-white py-3 rounded-xl font-bold text-sm transition-colors"
                                    >
                                        SUR LIEUX
                                    </button>
                                    <button
                                        onClick={async () => {
                                            if (!keycloak.token || !currentInterventionId) return;
                                            if (!confirm("Confirmer le retour ? Le véhicule rentrera à la caserne et l'intervention sera clôturée à son arrivée.")) return;
                                            try {
                                                // Signal return to simulator
                                                await api.updateIntervention(keycloak.token, currentInterventionId, { statut: "Retour caserne" });
                                                // Incident status will be updated by simulator when vehicle arrives
                                            } catch (e) {
                                                console.error(e);
                                                alert("Erreur lors de la mise à jour du statut");
                                            }
                                        }}
                                        className="flex-1 bg-emerald-600 hover:bg-emerald-500 text-white py-3 rounded-xl font-bold text-sm transition-colors uppercase"
                                    >
                                        RETOUR CASERNE
                                    </button>
                                </div>

                                <a
                                    href={`https://www.google.com/maps/dir/?api=1&destination=${currentIncident.latitude && currentIncident.longitude
                                        ? `${currentIncident.latitude},${currentIncident.longitude}`
                                        : encodeURIComponent(currentIncident.adresse_sinistre)
                                        }`}
                                    target="_blank"
                                    rel="noreferrer"
                                    className="bg-white text-slate-900 h-16 w-16 rounded-2xl shadow-lg hover:bg-slate-200 transition-colors flex items-center justify-center shrink-0"
                                >
                                    <Navigation className="h-6 w-6" />
                                </a>
                            </div>
                        </div>
                    </>
                ) : (
                    <div className="flex-1 flex flex-col items-center justify-center text-center p-8 text-slate-400 bg-slate-800/20 rounded-2xl border border-slate-800 border-dashed">
                        <div className="h-20 w-20 rounded-full bg-slate-800 flex items-center justify-center mb-6">
                            <Siren className="h-10 w-10 opacity-20" />
                        </div>
                        <h3 className="text-xl font-bold text-slate-200 mb-2">En attente d'ordre</h3>
                        <p className="max-w-xs mx-auto">Le véhicule n'est actuellement engagé sur aucune intervention.</p>
                    </div>
                )}
            </main>
        </div >
    )
}
