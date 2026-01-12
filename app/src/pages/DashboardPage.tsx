import { useState, useEffect, useCallback } from 'react'
import { useKeycloak } from '@react-keycloak/web'
import { Loader2, ShieldCheck } from "lucide-react"
import { useNavigate } from 'react-router-dom'
import { DashboardLayout } from '@/components/DashboardLayout'
import { Map } from '@/components/Map'
import { IncidentList } from '@/components/IncidentList'
import { IncidentDetails } from '@/components/IncidentDetails'
import { VehicleList } from '@/components/VehicleList'

// ... existing imports ...

// ... inside DashboardPage ...


import { api } from '@/services/api'
import type { Incident, Vehicle } from '@/services/api'
import '../App.css'

import { IncidentCreationModal } from '@/components/IncidentCreationModal'

// Debug Component


export function DashboardPage() {
    const { keycloak, initialized } = useKeycloak()
    const navigate = useNavigate()

    // State
    const [vehicles, setVehicles] = useState<Vehicle[] | null>(null)
    const [incidents, setIncidents] = useState<Incident[] | null>(null)
    const [isLoadingIncidents, setIsLoadingIncidents] = useState(false)
    const [apiError, setApiError] = useState<string | null>(null)
    const [availableVehiclesCount, setAvailableVehiclesCount] = useState<number | undefined>(undefined)
    const [newAlertsCount, setNewAlertsCount] = useState<number | undefined>(undefined)
    const [ongoingIncidentsCount, setOngoingIncidentsCount] = useState<number | undefined>(undefined)
    const [averageResponseTime, setAverageResponseTime] = useState<string | undefined>(undefined)
    const [selectedIncident, setSelectedIncident] = useState<Incident | null>(null)
    const [selectedVehicle, setSelectedVehicle] = useState<Vehicle | null>(null)
    const [activeTab, setActiveTab] = useState<'incidents' | 'vehicles'>('incidents')

    // Map Data
    const [casernes, setCasernes] = useState<any[] | null>(null)
    const [vehiclesMap, setVehiclesMap] = useState<any[] | null>(null)

    // Modal State
    const [isCreationModalOpen, setIsCreationModalOpen] = useState(false);



    const fetchStats = useCallback(async () => {
        try {
            if (!keycloak.token) return;

            const [vehicles, newAlerts, ongoing, interventions] = await Promise.all([
                api.fetchVehicles(keycloak.token),
                api.fetchNewAlerts(keycloak.token),
                api.fetchOngoingAlerts(keycloak.token),
                api.fetchInterventions(keycloak.token)
            ]);

            setAvailableVehiclesCount(vehicles.filter((v: any) => v.statut === 'Disponible').length)
            setNewAlertsCount(newAlerts.length)
            setOngoingIncidentsCount(ongoing.length)

            // Average Duration Calculation
            let avgTime = "--";
            if (interventions) {
                const completedInterventions = interventions.filter((i: any) => i.heure_debut && i.heure_fin);
                if (completedInterventions.length > 0) {
                    const totalDurationMs = completedInterventions.reduce((acc: number, curr: any) => {
                        const start = new Date(curr.heure_debut).getTime();
                        const end = new Date(curr.heure_fin).getTime();
                        return acc + (end - start);
                    }, 0);
                    const avgMs = totalDurationMs / completedInterventions.length;
                    const minutes = Math.floor(avgMs / 60000);
                    const seconds = Math.floor((avgMs % 60000) / 1000);
                    avgTime = `${minutes}m ${seconds}s`;
                } else {
                    avgTime = "0m";
                }
            }
            setAverageResponseTime(avgTime);

        } catch (error) {
            console.error("Erreur lors de la récupération des stats:", error)
        }
    }, [keycloak.token]);

    const fetchVehicles = useCallback(async () => {
        try {
            if (!keycloak.token) return;
            const data = await api.fetchVehicles(keycloak.token);
            setVehicles(data);
        } catch (error) {
            console.error("Erreur récupération véhicules:", error);
        }
    }, [keycloak.token]);



    const fetchIncidents = useCallback(async (silent = false) => {
        console.log(`DEBUG: fetchIncidents called. silent=${silent}`);
        if (!silent) setIsLoadingIncidents(true)
        setApiError(null)
        try {
            if (!keycloak.token) return;
            const data = await api.fetchIncidents(keycloak.token);
            // Sort: Most recent first
            data.sort((a: Incident, b: Incident) => new Date(b.heure_appel).getTime() - new Date(a.heure_appel).getTime());
            setIncidents(data)
        } catch (error: unknown) {
            console.error("Erreur lors de la récupération des incidents:", error)
            setApiError((error as Error).message || "Une erreur est survenue")
            setIncidents(null)
        } finally {
            if (!silent) setIsLoadingIncidents(false)
        }
    }, [keycloak.token]);

    const fetchMapData = useCallback(async () => {
        try {
            if (!keycloak.token) return;
            const [casernesData, vehiclesData] = await Promise.all([
                api.fetchCasernes(keycloak.token),
                api.fetchVehicles(keycloak.token)
            ]);

            // Ensure stable order for comparison
            casernesData.sort((a: any, b: any) => a.id_caserne - b.id_caserne);
            vehiclesData.sort((a: Vehicle, b: Vehicle) => a.id_vehicule - b.id_vehicule);

            setCasernes(casernesData);
            setVehiclesMap(vehiclesData);
        } catch (error) {
            console.error("Erreur chargement carte:", error);
        }
    }, [keycloak.token]);

    const handleCreateIncident = async (data: unknown) => {
        try {
            await api.createIncident(keycloak.token, data);
            // Fermer la modale
            setIsCreationModalOpen(false);
            // Recharger les données
            fetchIncidents();
            fetchStats();
            fetchMapData();
        } catch (error) {
            console.error("Failed to create incident:", error);
            throw error; // Re-throw to be handled by the modal
        }
    };

    // Initial fetch on load
    useEffect(() => {
        if (keycloak.authenticated) {
            if (!incidents) fetchIncidents();
            fetchVehicles(); // Fetch vehicles
            fetchStats();
            fetchMapData();
        }
    }, [keycloak.authenticated, fetchIncidents, fetchStats, fetchMapData, incidents]); // Note: fetchVehicles usually not in deps here in original code? Or was it?
    // Original code had: [keycloak.authenticated, fetchIncidents, fetchStats, fetchMapData, incidents]
    // And also `fetchVehicles` in the closure? No it was called.
    // Let's add it to deps to be safe and cleaner.
    // Actually, earlier version had it. I will follow Step 652 `viewed_file`.
    // Line 134: `[keycloak.authenticated, fetchIncidents, fetchStats, fetchMapData, incidents]`
    // It missed `fetchVehicles` in deps? No wait.
    // Let's add it.

    // WebSocket Connection
    useEffect(() => {
        if (!keycloak.authenticated) return;

        let ws: WebSocket;
        let reconnectTimeout: ReturnType<typeof setTimeout>;

        const connect = () => {
            ws = new WebSocket("ws://localhost:8000/ws");

            ws.onopen = () => {
                console.log("Connecté au serveur WebSocket");
            };

            ws.onmessage = (event) => {
                try {
                    const message = JSON.parse(event.data);
                    // console.log("Message WebSocket reçu:", message);

                    if (message.type === "UPDATE_INCIDENTS") {
                        fetchIncidents(true); // Silent refresh
                        fetchStats();
                        fetchMapData();
                    } else if (message.type === "UPDATE_VEHICLES") {
                        fetchStats();
                        fetchVehicles(); // Re-fetch vehicles on update!
                        fetchIncidents(true); // Silent refresh
                        fetchMapData();
                    }
                } catch (e) {
                    console.error("Erreur de traitement du message WS:", e);
                }
            };

            ws.onclose = () => {
                console.log("Déconnecté du serveur WebSocket, tentative de reconnexion...");
                reconnectTimeout = setTimeout(connect, 3000);
            };
        };

        connect();

        return () => {
            if (ws) ws.close();
            if (reconnectTimeout) clearTimeout(reconnectTimeout);
        };
    }, [keycloak.authenticated, fetchVehicles, fetchIncidents, fetchStats, fetchMapData]);

    if (!initialized) {
        return (
            <div className="flex min-h-screen items-center justify-center bg-[#0F172A]">
                <div className="flex flex-col items-center gap-4 text-slate-200">
                    <Loader2 className="h-10 w-10 animate-spin text-indigo-500" />
                    <span className="text-lg font-medium tracking-wide">Initialisation du système...</span>
                </div>
            </div>
        )
    }

    if (!keycloak.authenticated) {
        return (
            <div className="flex min-h-screen flex-col items-center justify-center bg-[#0F172A] px-4 py-12 sm:px-6 lg:px-8 relative overflow-hidden">
                <div className="absolute top-0 left-0 w-full h-full overflow-hidden z-0">
                    <div className="absolute -top-20 -left-20 w-96 h-96 bg-indigo-500/20 rounded-full blur-3xl"></div>
                    <div className="absolute top-1/2 -right-20 w-80 h-80 bg-purple-500/10 rounded-full blur-3xl"></div>
                </div>

                <div className="w-full max-w-md space-y-8 relative z-10 backdrop-blur-sm bg-slate-800/50 p-8 rounded-2xl border border-slate-700 shadow-2xl">
                    <div className="text-center">
                        <div className="mx-auto flex h-20 w-20 items-center justify-center rounded-2xl bg-gradient-to-br from-indigo-500 to-purple-600 shadow-lg shadow-indigo-500/30">
                            <ShieldCheck className="h-10 w-10 text-white" />
                        </div>
                        <h2 className="mt-6 text-3xl font-bold tracking-tight text-white">
                            PinPon
                        </h2>
                        <p className="mt-2 text-sm text-slate-400">
                            Plateforme de gestion opérationnelle
                        </p>
                    </div>

                    <div className="mt-8">
                        <button
                            onClick={() => keycloak.login()}
                            className="group relative flex w-full justify-center rounded-xl bg-indigo-600 px-4 py-3.5 text-sm font-semibold text-white hover:bg-indigo-500 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-500 shadow-lg shadow-indigo-900/20 transition-all hover:scale-[1.02]"
                        >
                            <span className="absolute inset-y-0 left-0 flex items-center pl-3">
                                <ShieldCheck className="h-5 w-5 text-indigo-200 group-hover:text-white transition-colors" aria-hidden="true" />
                            </span>
                            Connexion sécurisée
                        </button>
                    </div>
                </div>
            </div>
        )
    }

    return (
        <DashboardLayout
            availableVehiclesCount={availableVehiclesCount}
            newAlertsCount={newAlertsCount}
            ongoingIncidentsCount={ongoingIncidentsCount}
            onNewIncidentClick={() => setIsCreationModalOpen(true)}
            averageResponseTime={averageResponseTime}
        >

            <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 h-full">
                {/* Main Map Area */}
                <div className="lg:col-span-9 h-[60vh] lg:h-full min-h-[400px] relative">
                    <Map incidents={incidents} casernes={casernes} vehicules={vehiclesMap} selectedIncident={selectedIncident} selectedVehicle={selectedVehicle} />
                </div>

                {/* Right Sidebar - Tabbed Interface */}
                <div className="lg:col-span-3 h-full flex flex-col gap-4">
                    <div className="flex p-1 bg-slate-900/50 rounded-xl border border-slate-700/50">
                        <button
                            onClick={() => setActiveTab('incidents')}
                            className={`flex-1 py-2 text-xs font-medium rounded-lg transition-all ${activeTab === 'incidents' ? 'bg-slate-700 text-white shadow' : 'text-slate-400 hover:text-slate-200'}`}
                        >
                            Interventions
                        </button>
                        <button
                            onClick={() => setActiveTab('vehicles')}
                            className={`flex-1 py-2 text-xs font-medium rounded-lg transition-all ${activeTab === 'vehicles' ? 'bg-slate-700 text-white shadow' : 'text-slate-400 hover:text-slate-200'}`}
                        >
                            Véhicules
                        </button>
                    </div>

                    {activeTab === 'incidents' ? (
                        selectedIncident ? (
                            <IncidentDetails
                                incident={selectedIncident}
                                allVehicles={vehiclesMap}
                                onClose={() => setSelectedIncident(null)}
                                onUpdate={() => {
                                    fetchIncidents();
                                    fetchStats();
                                    fetchMapData();
                                }}
                                onVehicleSelect={(vehicle) => setSelectedVehicle(vehicle)}
                            />
                        ) : (
                            <>
                                <IncidentList
                                    incidents={incidents}
                                    limit={5}
                                    isLoading={isLoadingIncidents}
                                    error={apiError}
                                    onIncidentClick={(incident) => {
                                        setSelectedIncident(incident);
                                        setSelectedVehicle(null);
                                    }}
                                />

                                <button
                                    onClick={() => navigate('/qg/incidents')}
                                    className="mt-auto w-full py-3 bg-[#1E293B] hover:bg-slate-700 text-slate-300 text-xs font-medium uppercase tracking-wider rounded-xl border border-slate-700/50 transition-colors"
                                >
                                    Voir toutes les interventions
                                </button>
                            </>
                        )
                    ) : (
                        <VehicleList
                            vehicles={vehiclesMap}
                            isLoading={!vehiclesMap && !casernes}
                            onVehicleClick={(vehicle) => {
                                setSelectedVehicle(vehicle);
                                setSelectedIncident(null);
                            }}
                        />
                    )}
                </div>
            </div>

            <IncidentCreationModal
                isOpen={isCreationModalOpen}
                onClose={() => setIsCreationModalOpen(false)}
                onSubmit={handleCreateIncident}
            />
        </DashboardLayout >
    )
}
