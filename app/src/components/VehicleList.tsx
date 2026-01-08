import { useState } from 'react';
import type { Vehicle } from '@/services/api';
import { MapPin, Truck, Filter, Check, ArrowUp, ArrowDown } from 'lucide-react';

interface VehicleListProps {
    vehicles: Vehicle[] | null;
    isLoading: boolean;
    onVehicleClick?: (vehicle: Vehicle) => void;
}



// Mapping des types de véhicules (basé sur la BDD)
const VEHICLE_TYPES: Record<number, string> = {
    1: 'VSAV',
    2: 'VRM',
    3: 'FPT',
    4: 'EPA',
    5: 'VSR',
    6: 'VL',
    7: 'CCF',
};

export function VehicleList({ vehicles, isLoading, onVehicleClick }: VehicleListProps) {
    const [selectedStatuses, setSelectedStatuses] = useState<string[]>(['Disponible', 'Indisponible', 'En intervention']);
    const [isFilterOpen, setIsFilterOpen] = useState(false);
    const [sortDirection, setSortDirection] = useState<'asc' | 'desc'>('asc');

    // Extract unique statuses from vehicles or use defaults
    const availableStatuses = Array.from(new Set(vehicles?.map(v => v.statut) || ['Disponible', 'Indisponible', 'En intervention']));

    const toggleStatus = (status: string) => {
        setSelectedStatuses(prev =>
            prev.includes(status)
                ? prev.filter(s => s !== status)
                : [...prev, status]
        );
    };

    const filteredVehicles = vehicles?.filter(v => selectedStatuses.includes(v.statut)) || [];

    // Sort vehicles by ID
    const sortedVehicles = [...filteredVehicles].sort((a, b) => {
        return sortDirection === 'asc'
            ? a.id_vehicule - b.id_vehicule
            : b.id_vehicule - a.id_vehicule;
    });

    const getStatusColor = (status: string) => {
        switch (status.toLowerCase()) {
            case "disponible": return "bg-green-500/20 text-green-300 border-green-500/50";
            case "indisponible": return "bg-red-500/20 text-red-300 border-red-500/50";
            case "en intervention": return "bg-amber-500/20 text-amber-300 border-amber-500/50";
            default: return "bg-slate-500/20 text-slate-300 border-slate-500/50";
        }
    };

    if (isLoading) {
        return (
            <div className="flex flex-col gap-2 animate-pulse">
                {[1, 2, 3, 4, 5].map((i) => (
                    <div key={i} className="h-12 rounded-lg bg-slate-800/50"></div>
                ))}
            </div>
        );
    }

    if (!vehicles || vehicles.length === 0) {
        return (
            <div className="p-8 text-center text-slate-400">
                <Truck className="h-8 w-8 mx-auto mb-2 opacity-50" />
                <p>Aucun véhicule</p>
            </div>
        );
    }

    return (
        <div className="flex flex-col flex-1 min-h-0 bg-slate-800/50 rounded-xl border border-slate-700/50 overflow-hidden" style={{ maxHeight: '72vh' }}>
            {/* Header / Toolbar */}
            <div className="flex items-center justify-between p-3 border-b border-slate-700/50 bg-slate-800">
                <span className="text-xs font-semibold text-slate-300 uppercase tracking-wider">
                    {filteredVehicles.length} / {vehicles.length} Véhicules
                </span>

                <div className="relative">
                    <button
                        onClick={() => setIsFilterOpen(!isFilterOpen)}
                        className={`p-1.5 hover:bg-slate-700 rounded-lg transition-colors ${isFilterOpen ? 'text-indigo-400 bg-slate-700' : 'text-slate-400'}`}
                        title="Filtrer par statut"
                    >
                        <Filter className="h-4 w-4" />
                    </button>

                    {isFilterOpen && (
                        <div className="absolute right-0 top-full mt-2 w-48 bg-slate-800 border border-slate-700 rounded-lg shadow-xl z-20 p-2 space-y-1">
                            <div className="text-[10px] font-bold text-slate-500 uppercase px-2 py-1">Filtrer par statut</div>
                            {availableStatuses.map(status => (
                                <button
                                    key={status}
                                    onClick={() => toggleStatus(status)}
                                    className="flex items-center justify-between w-full px-2 py-1.5 text-xs text-slate-300 hover:bg-slate-700 rounded text-left"
                                >
                                    <span className="capitalize">{status}</span>
                                    {selectedStatuses.includes(status) && <Check className="h-3 w-3 text-indigo-400" />}
                                </button>
                            ))}
                        </div>
                    )}
                </div>
            </div>

            {/* Table */}
            <div className="overflow-auto flex-1 custom-scrollbar">
                <table className="w-full text-left border-collapse">
                    <thead className="bg-slate-900 sticky top-0 z-10 text-xs text-slate-400 font-medium shadow-sm">
                        <tr>
                            <th
                                className="p-3 border-b border-slate-700 cursor-pointer hover:bg-slate-800 transition-colors group select-none"
                                onClick={() => setSortDirection(prev => prev === 'asc' ? 'desc' : 'asc')}
                                title="Trier par ID"
                            >
                                <div className="flex items-center gap-1">
                                    ID
                                    {sortDirection === 'asc' ? <ArrowUp className="h-3 w-3 text-indigo-400" /> : <ArrowDown className="h-3 w-3 text-indigo-400" />}
                                </div>
                            </th>
                            <th className="p-3 border-b border-slate-700">Immat.</th>
                            <th className="p-3 border-b border-slate-700">Type</th>
                            <th className="p-3 border-b border-slate-700 text-right">Statut</th>
                            <th className="p-3 border-b border-slate-700 w-8"></th>
                        </tr>
                    </thead>
                    <tbody className="text-sm divide-y divide-slate-700/50">
                        {sortedVehicles.map((vehicle) => (
                            <tr
                                key={vehicle.id_vehicule}
                                onClick={() => onVehicleClick?.(vehicle)}
                                className="group hover:bg-slate-700/50 cursor-pointer transition-colors"
                            >
                                <td className="p-3 font-mono text-slate-500 text-xs">#{vehicle.id_vehicule}</td>
                                <td className="p-3 font-semibold text-slate-200">{vehicle.immatriculation}</td>
                                <td className="p-3 text-slate-400 text-xs text-center font-medium">
                                    <span className="px-1.5 py-0.5 rounded bg-slate-700/50 border border-slate-600/50">
                                        {vehicle.id_type_engin ? (VEHICLE_TYPES[vehicle.id_type_engin] || vehicle.id_type_engin) : '-'}
                                    </span>
                                </td>
                                <td className="p-3 text-right">
                                    <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-medium border ${getStatusColor(vehicle.statut)}`}>
                                        {vehicle.statut}
                                    </span>
                                </td>
                                <td className="p-3 text-center">
                                    <MapPin className="h-3 w-3 text-slate-600 group-hover:text-indigo-400 transition-colors" />
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>
        </div>
    );
}
