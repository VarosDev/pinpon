import { useState } from 'react';
import { AlertTriangle, MapPin, CheckCircle2, Flame, Droplets, Zap, Filter, Check, Loader2 } from "lucide-react";
import type { Incident } from '@/services/api';

interface IncidentListProps {
    incidents: Incident[] | null;
    isLoading: boolean;
    error: string | null;
    onIncidentClick?: (incident: Incident) => void;
    limit?: number;
}

const getStatusColor = (status: string) => {
    switch (status.toLowerCase()) {
        case "nouveau": return "bg-red-500 text-white border-red-600";
        case "en cours": return "bg-amber-500 text-white border-amber-600";
        case "terminé": return "bg-emerald-500 text-white border-emerald-600";
        default: return "bg-blue-500 text-white border-blue-600";
    }
};

const getTypeIcon = (description: string) => {
    const lower = description.toLowerCase();
    if (lower.includes("feu") || lower.includes("incendie")) return <Flame className="h-4 w-4 text-orange-400" />;
    if (lower.includes("eau") || lower.includes("inondation") || lower.includes("noyade")) return <Droplets className="h-4 w-4 text-blue-400" />;
    if (lower.includes("gaz") || lower.includes("fuite")) return <Zap className="h-4 w-4 text-yellow-400" />;
    return <AlertTriangle className="h-4 w-4 text-red-400" />;
}

export function IncidentList({ incidents, isLoading, error, onIncidentClick, limit }: IncidentListProps) {
    const [selectedStatuses, setSelectedStatuses] = useState<string[]>(['Nouveau', 'En cours']);
    const [isFilterOpen, setIsFilterOpen] = useState(false);

    // Extract unique statuses from incidents or use defaults
    // Note: status might be mixed case from API, best to normalize or use known set
    const availableStatuses = ['Nouveau', 'En cours', 'Terminé'];

    const toggleStatus = (status: string) => {
        setSelectedStatuses(prev =>
            prev.includes(status)
                ? prev.filter(s => s !== status)
                : [...prev, status]
        );
    };

    let filteredIncidents = incidents?.filter(i => {
        const status = i.statut === "En attente" ? "Nouveau" : i.statut; // Normalize
        return selectedStatuses.includes(status);
    }) || [];

    if (limit) {
        filteredIncidents = filteredIncidents.slice(0, limit);
    }

    if (isLoading) {
        return (
            <div className="flex flex-1 items-center justify-center p-8">
                <Loader2 className="h-8 w-8 animate-spin text-indigo-500" />
            </div>
        );
    }

    if (error) {
        return (
            <div className="rounded-xl bg-red-900/20 border border-red-900/50 p-4 text-red-200">
                <p className="flex items-center gap-2"><AlertTriangle className="h-4 w-4" /> Erreur de chargement</p>
                <p className="text-xs opacity-70 mt-1">{error}</p>
            </div>
        );
    }

    return (
        <div className="flex flex-col flex-1 min-h-0">
            {/* Header with Filter */}
            <div className="flex items-center justify-between mb-4 px-1">
                <h2 className="text-xl font-bold tracking-tight">Interventions <span className="text-sm font-normal text-slate-500 ml-2">({filteredIncidents.length})</span></h2>

                <div className="relative z-20">
                    <button
                        onClick={() => setIsFilterOpen(!isFilterOpen)}
                        className={`text-xs flex items-center gap-1 font-medium transition-colors ${isFilterOpen ? 'text-indigo-400' : 'text-indigo-500 hover:text-indigo-400'}`}
                    >
                        Filtrer <Filter size={12} />
                    </button>

                    {isFilterOpen && (
                        <div className="absolute right-0 top-full mt-2 w-40 bg-slate-800 border border-slate-700 rounded-lg shadow-xl p-2 space-y-1">
                            <div className="text-[10px] font-bold text-slate-500 uppercase px-2 py-1">Statuts</div>
                            {availableStatuses.map(status => (
                                <button
                                    key={status}
                                    onClick={() => toggleStatus(status)}
                                    className="flex items-center justify-between w-full px-2 py-1.5 text-xs text-slate-300 hover:bg-slate-700 rounded text-left"
                                >
                                    <span>{status}</span>
                                    {selectedStatuses.includes(status) && <Check className="h-3 w-3 text-indigo-400" />}
                                </button>
                            ))}
                        </div>
                    )}
                </div>
            </div>

            {(!incidents || incidents.length === 0) ? (
                <div className="rounded-xl bg-slate-800/50 border border-slate-700 p-8 text-center text-slate-400">
                    <CheckCircle2 className="h-8 w-8 mx-auto mb-2 opacity-50" />
                    <p>Aucun incident en cours</p>
                </div>
            ) : filteredIncidents.length === 0 ? (
                <div className="rounded-xl bg-slate-800/50 border border-slate-700 p-8 text-center text-slate-400">
                    <Filter className="h-8 w-8 mx-auto mb-2 opacity-50" />
                    <p>Aucun incident correspondant aux filtres</p>
                </div>
            ) : (
                <div className="flex flex-col gap-4 overflow-y-auto pr-2 custom-scrollbar flex-1 min-h-0 pb-2">
                    {filteredIncidents.map((incident) => (
                        <div
                            key={incident.id_incident}
                            onClick={() => onIncidentClick?.(incident)}
                            className="group relative overflow-hidden rounded-xl bg-slate-800 border border-slate-700 hover:border-slate-500 transition-all duration-300 shadow-lg hover:shadow-xl hover:bg-slate-750 cursor-pointer shrink-0"
                        >
                            {/* Status Bar Indicator */}
                            <div className={`absolute left-0 top-0 bottom-0 w-1 ${getStatusColor(incident.statut).split(' ')[0]}`} />

                            <div className="p-4 pl-5">
                                <div className="flex justify-between items-start mb-2">
                                    <div className="flex items-center gap-2">
                                        {getTypeIcon(incident.description)}
                                        <span className="font-semibold text-slate-100 text-sm truncate max-w-[180px]">
                                            {incident.description}
                                        </span>
                                    </div>
                                    <div className="flex items-center gap-2">
                                        {incident.statut_intervention && (
                                            <span className="text-[9px] text-slate-400 font-medium uppercase tracking-wide px-1.5 py-0.5 bg-slate-700/50 rounded border border-slate-600/50">
                                                {incident.statut_intervention}
                                            </span>
                                        )}
                                        <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${getStatusColor(incident.statut)} uppercase tracking-wider`}>
                                            {incident.statut}
                                        </span>
                                    </div>
                                </div>

                                <div className="flex items-center gap-2 text-slate-400 text-xs mb-3">
                                    <MapPin className="h-3 w-3" />
                                    <span className="truncate">{incident.adresse_sinistre}</span>
                                </div>

                                {/* Timer / Progress Bar Simulation */}
                                <div className="space-y-1">
                                    <div className="flex justify-between text-[10px] text-slate-500 font-mono">
                                        <span>Temps restant estimé</span>
                                        <span className="text-slate-300">--min</span>
                                    </div>
                                    <div className="h-1.5 w-full bg-slate-900 rounded-full overflow-hidden">
                                        <div className="h-full bg-slate-600 rounded-full w-1/3 group-hover:bg-primary transition-colors duration-500"></div>
                                    </div>
                                </div>
                            </div>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
}
