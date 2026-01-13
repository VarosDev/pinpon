import { useState, useEffect } from 'react';
import { useKeycloak } from '@react-keycloak/web';
import { ArrowLeft, MapPin, Clock, Truck, Plus, X, ChevronDown, Check } from 'lucide-react';
import { api, type Incident, type Vehicle } from '@/services/api';

interface IncidentDetailsProps {
    incident: Incident;
    onClose: () => void;
    onUpdate: () => void; // Called when incident or vehicles change
    allVehicles: Vehicle[] | null;
    onVehicleSelect?: (vehicle: Vehicle) => void;
}

const VEHICLE_TYPES: Record<number, string> = {
    1: 'VSAV',
    2: 'VRM',
    3: 'FPT',
    4: 'EPA',
    5: 'VSR',
    6: 'VL',
    7: 'CCF',
};

export function IncidentDetails({ incident, onClose, onUpdate, allVehicles, onVehicleSelect }: IncidentDetailsProps) {
    const { keycloak } = useKeycloak();
    const [status, setStatus] = useState(incident.statut);
    const [assignedVehicles, setAssignedVehicles] = useState<Vehicle[]>([]);
    const [isLoadingVehicles, setIsLoadingVehicles] = useState(false);
    const [isAssigning, setIsAssigning] = useState(false);
    const [isStatusOpen, setIsStatusOpen] = useState(false);

    const [idIntervention, setIdIntervention] = useState<number | null>(null);

    // Load assigned vehicles
    useEffect(() => {
        const loadVehicles = async () => {
            if (!keycloak.token || !incident.id_incident) return;

            // Only show loading state if we don't have vehicles yet to prevent flickering on updates
            if (assignedVehicles.length === 0) {
                setIsLoadingVehicles(true);
            }

            try {
                // 1. Find the intervention for this incident
                const interventions = await api.fetchInterventions(keycloak.token, undefined, incident.id_incident);
                const intervention = interventions.find((i: any) => i.id_incident === incident.id_incident);

                if (intervention) {
                    setIdIntervention(intervention.id_intervention);
                    // 2. Fetch vehicles for the intervention
                    const linkedVehicles = await api.fetchVehiclesOnIncident(keycloak.token, intervention.id_intervention);

                    if (allVehicles) {
                        const assignedIds = new Set(linkedVehicles.map((v: any) => v.id_vehicule));
                        const vehicles = allVehicles.filter(v => assignedIds.has(v.id_vehicule));
                        setAssignedVehicles(vehicles);
                    }
                } else {
                    setIdIntervention(null);
                    setAssignedVehicles([]);
                }
            } catch (error) {
                console.error("Failed to load assigned vehicles", error);
            } finally {
                setIsLoadingVehicles(false);
            }
        };
        loadVehicles();
    }, [incident.id_incident, keycloak.token, allVehicles]);

    const handleStatusChange = async (newStatus: string) => {
        if (!keycloak.token) return;
        try {
            await api.updateIncident(keycloak.token, incident.id_incident, { statut: newStatus });
            setStatus(newStatus);
            // If status changed to Terminé, close assignment mode
            if (newStatus === 'Terminé') setIsAssigning(false);
            onUpdate();
        } catch (error) {
            console.error("Failed to update status", error);
        }
    };

    const handleAssignVehicle = async (vehicleId: number) => {
        if (!keycloak.token || !idIntervention) {
            alert("Impossible d'assigner : intervention non trouvée.");
            return;
        }
        try {
            await api.assignVehicleToIncident(keycloak.token, vehicleId, idIntervention);
            // Refresh assigned vehicles
            // Optimistically update?
            if (allVehicles) {
                const vehicle = allVehicles.find(v => v.id_vehicule === vehicleId);
                if (vehicle) {
                    setAssignedVehicles(prev => [...prev, vehicle]);
                }
            }
            setIsAssigning(false);
            onUpdate();
        } catch (error) {
            console.error("Failed to assign vehicle", error);
            alert("Impossible d'assigner le véhicule (déjà engagé ?)");
        }
    };

    // Filter available vehicles (not already assigned)
    const availableVehicles = allVehicles?.filter(v =>
        !assignedVehicles.some(av => av.id_vehicule === v.id_vehicule) &&
        v.statut === 'Disponible'
    ) || [];

    const getStatusColor = (s: string) => {
        switch (s.toLowerCase()) {
            case "nouveau": return "bg-red-500 text-white";
            case "en cours": return "bg-amber-500 text-white";
            case "terminé": return "bg-emerald-500 text-white";
            default: return "bg-slate-500 text-white";
        }
    };

    return (
        <div className="flex flex-col h-full bg-slate-900/50 rounded-xl border border-slate-700/50 overflow-hidden">
            {/* Header */}
            <div className="p-4 border-b border-slate-700/50 bg-slate-800 flex flex-col gap-3">
                <button
                    onClick={onClose}
                    className="flex items-center gap-2 text-xs font-medium text-slate-400 hover:text-slate-200 transition-colors w-fit"
                >
                    <ArrowLeft size={14} /> Retour à la liste
                </button>

                <div>
                    <h2 className="text-lg font-bold text-white leading-tight mb-1">{incident.description}</h2>
                    <div className="flex items-center gap-2 text-slate-400 text-xs">
                        <MapPin size={12} /> {incident.adresse_sinistre}
                    </div>
                </div>

                <div className="flex items-center justify-between mt-1 relative">
                    <span className="text-xs text-slate-500 flex items-center gap-1">
                        <Clock size={12} /> {new Date(incident.heure_appel).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                    </span>

                    <div className="relative">
                        <button
                            onClick={() => setIsStatusOpen(!isStatusOpen)}
                            className={`flex items-center gap-2 text-xs font-bold px-3 py-1.5 rounded-lg border border-transparent hover:border-white/10 transition-all ${getStatusColor(status)} shadow-lg shadow-black/20`}
                        >
                            <span className="uppercase tracking-wide">{status}</span>
                            <ChevronDown size={14} className={`transition-transform duration-200 ${isStatusOpen ? 'rotate-180' : ''}`} />
                        </button>

                        {isStatusOpen && (
                            <>
                                <div
                                    className="fixed inset-0 z-10"
                                    onClick={() => setIsStatusOpen(false)}
                                ></div>
                                <div className="absolute right-0 top-full mt-2 w-40 bg-slate-800 border border-slate-700 rounded-lg shadow-xl z-20 py-1 overflow-hidden animate-in fade-in zoom-in-95 duration-200">
                                    <div className="text-[10px] font-bold text-slate-500 uppercase px-3 py-2 bg-slate-900/50 border-b border-slate-700/50">
                                        Changer le statut
                                    </div>
                                    {['Nouveau', 'En cours', 'Terminé'].map((s) => (
                                        <button
                                            key={s}
                                            onClick={() => {
                                                handleStatusChange(s);
                                                setIsStatusOpen(false);
                                            }}
                                            className={`w-full text-left px-3 py-2 text-xs font-medium flex items-center justify-between group hover:bg-slate-700/50 transition-colors ${status === s ? 'text-white bg-slate-700/30' : 'text-slate-400'}`}
                                        >
                                            <div className="flex items-center gap-2">
                                                <div className={`h-1.5 w-1.5 rounded-full ${s === 'Nouveau' ? 'bg-red-500' : s === 'En cours' ? 'bg-amber-500' : 'bg-emerald-500'}`}></div>
                                                {s}
                                            </div>
                                            {status === s && <Check size={12} className="text-indigo-400" />}
                                        </button>
                                    ))}
                                </div>
                            </>
                        )}
                    </div>
                </div>
            </div>

            {/* Content */}
            <div className="flex-1 overflow-y-auto p-4 custom-scrollbar space-y-6">

                {/* Vehicles Section */}
                <div>
                    <div className="flex items-center justify-between mb-3">
                        <h3 className="text-sm font-semibold text-slate-200 flex items-center gap-2">
                            <Truck size={14} className="text-indigo-400" />
                            Véhicules engagés ({assignedVehicles.length})
                        </h3>
                        {status !== 'Terminé' && (
                            <button
                                onClick={() => setIsAssigning(!isAssigning)}
                                className="text-xs bg-indigo-600 hover:bg-indigo-500 text-white px-2 py-1 rounded flex items-center gap-1 transition-colors"
                            >
                                <Plus size={12} /> Ajouter
                            </button>
                        )}
                    </div>

                    {isAssigning && (
                        <div className="mb-4 bg-slate-800 p-3 rounded-lg border border-slate-700 animate-in fade-in slide-in-from-top-2">
                            <div className="flex justify-between items-center mb-2">
                                <span className="text-xs font-medium text-slate-400">Véhicules disponibles</span>
                                <button onClick={() => setIsAssigning(false)}><X size={14} className="text-slate-500 hover:text-slate-300" /></button>
                            </div>
                            <div className="max-h-32 overflow-y-auto custom-scrollbar space-y-1">
                                {availableVehicles.length > 0 ? availableVehicles.map(v => (
                                    <button
                                        key={v.id_vehicule}
                                        onClick={() => handleAssignVehicle(v.id_vehicule)}
                                        className="w-full text-left px-2 py-1.5 rounded hover:bg-slate-700 text-xs text-slate-300 flex justify-between items-center group"
                                    >
                                        <span>{v.immatriculation} ({v.id_type_engin ? (VEHICLE_TYPES[v.id_type_engin] || v.id_type_engin) : '-'})</span>
                                        <Plus size={12} className="opacity-0 group-hover:opacity-100 text-indigo-400" />
                                    </button>
                                )) : (
                                    <div className="text-xs text-slate-500 py-2 text-center">Aucun véhicule disponible</div>
                                )}
                            </div>
                        </div>
                    )}

                    <div className="space-y-2">
                        {isLoadingVehicles ? (
                            <div className="text-xs text-slate-500 text-center py-2">Chargement...</div>
                        ) : assignedVehicles.length > 0 ? (
                            assignedVehicles.map(v => (
                                <div
                                    key={v.id_vehicule}
                                    onClick={() => onVehicleSelect?.(v)}
                                    className="flex items-center justify-between p-2 bg-slate-800/50 rounded border border-slate-700/50 cursor-pointer hover:bg-slate-700/50 hover:border-slate-600 transition-all group"
                                >
                                    <div className="flex items-center gap-2">
                                        <div className="h-2 w-2 rounded-full bg-green-500 group-hover:scale-125 transition-transform"></div>
                                        <div className="flex flex-col">
                                            <span className="text-xs font-medium text-slate-200">{v.immatriculation}</span>
                                            <span className="text-[10px] text-slate-500">
                                                {v.id_type_engin ? (VEHICLE_TYPES[v.id_type_engin] || `Type ${v.id_type_engin}`) : '-'}
                                            </span>
                                        </div>
                                    </div>
                                    <MapPin size={14} className="text-slate-600 group-hover:text-indigo-400 transition-colors" />
                                </div>
                            ))
                        ) : (
                            <div className="text-xs text-slate-500 italic text-center py-4 border border-dashed border-slate-700 rounded-lg">
                                Aucun véhicule engagé sur cette intervention
                            </div>
                        )}
                    </div>
                </div>

                {/* Additional Info / Logs could go here */}

            </div>
        </div>
    );
}
