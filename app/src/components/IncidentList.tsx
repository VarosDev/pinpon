import { AlertTriangle, Clock, MapPin, CheckCircle2, Flame, Droplets, Zap } from "lucide-react";

interface Incident {
    id_incident: number;
    description: string;
    adresse_sinistre: string;
    heure_appel: string;
    id_type_incident: number;
    statut: string;
    latitude: number;
    longitude: number;
}

interface IncidentListProps {
    incidents: Incident[] | null;
    isLoading: boolean;
    error: string | null;
}

const getStatusColor = (status: string) => {
    switch (status.toLowerCase()) {
        case "nouveau": return "bg-red-500 text-white border-red-600";
        case "en cours": return "bg-amber-500 text-white border-amber-600";
        case "terminé": return "bg-emerald-500 text-white border-emerald-600";
        case "en attente": return "bg-slate-500 text-white border-slate-600";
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

export function IncidentList({ incidents, isLoading, error }: IncidentListProps) {
    if (isLoading) {
        return (
            <div className="flex flex-col gap-4 animate-pulse">
                {[1, 2, 3].map((i) => (
                    <div key={i} className="h-32 rounded-xl bg-slate-800/50"></div>
                ))}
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

    if (!incidents || incidents.length === 0) {
        return (
            <div className="rounded-xl bg-slate-800/50 border border-slate-700 p-8 text-center text-slate-400">
                <CheckCircle2 className="h-8 w-8 mx-auto mb-2 opacity-50" />
                <p>Aucun incident en cours</p>
            </div>
        );
    }

    return (
        <div className="flex flex-col gap-4 overflow-y-auto pr-2 max-h-[calc(100vh-200px)] custom-scrollbar">
            {incidents.map((incident) => (
                <div
                    key={incident.id_incident}
                    className="group relative overflow-hidden rounded-xl bg-slate-800 border border-slate-700 hover:border-slate-500 transition-all duration-300 shadow-lg hover:shadow-xl hover:bg-slate-750"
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
                            <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${getStatusColor(incident.statut)} uppercase tracking-wider`}>
                                {incident.statut}
                            </span>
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

                        <div className="mt-3 flex justify-end">
                            <button className="text-[10px] font-medium text-slate-400 hover:text-white transition-colors flex items-center gap-1">
                                Détails &rarr;
                            </button>
                        </div>
                    </div>
                </div>
            ))}
        </div>
    );
}
