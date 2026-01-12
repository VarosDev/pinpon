import { useState } from 'react';
import { X, AlertTriangle, MapPin, FileText, Loader2, CheckCircle2 } from 'lucide-react';

/**
 * Sanitize user input to prevent injection attacks
 * Removes control characters and limits length
 */
const sanitizeInput = (value: string, maxLength: number = 1000): string => {
    if (!value) return value;
    // Remove null bytes and control characters (except newlines and tabs for description)
    // eslint-disable-next-line no-control-regex
    const sanitized = value.replace(/[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]/g, '');
    return sanitized.trim().slice(0, maxLength);
};

interface IncidentCreationModalProps {
    isOpen: boolean;
    onClose: () => void;
    onSubmit: (data: unknown) => Promise<void>;
}

// Hardcoded types based on init.sql for now
const INCIDENT_TYPES = [
    { id: 1, label: 'Secours à personnes', code: 'SAP', color: 'bg-green-500' },
    { id: 2, label: 'Accident de la route', code: 'AVP', color: 'bg-blue-500' },
    { id: 3, label: 'Incendie', code: 'INC', color: 'bg-red-500' },
    { id: 4, label: 'Risques technologiques', code: 'TECH', color: 'bg-orange-500' },
    { id: 5, label: 'Sauvetages / Assistance', code: 'SAUV', color: 'bg-yellow-500' },
    { id: 6, label: 'Infrastructures', code: 'INFRA', color: 'bg-gray-500' },
    { id: 7, label: 'Environnement', code: 'ENV', color: 'bg-teal-500' },
];

export function IncidentCreationModal({ isOpen, onClose, onSubmit }: IncidentCreationModalProps) {
    const [isLoading, setIsLoading] = useState(false);
    const [selectedType, setSelectedType] = useState<number | null>(null);
    const [description, setDescription] = useState('');
    const [address, setAddress] = useState('');
    const [error, setError] = useState<string | null>(null);
    const [coords, setCoords] = useState<{ lat: number; lon: number } | null>(null);
    const [isGeocoding, setIsGeocoding] = useState(false);

    if (!isOpen) return null;

    const geocodeAddress = async (addr: string) => {
        if (!addr || addr.length < 5) return;

        setIsGeocoding(true);
        // Reset coords if strictly required, but usually we keep last valid or let user finish typing
        // setCoords(null); 

        try {
            // Widen box for Greater Lyon Area
            const viewbox = "4.6,46.1,5.3,45.4";
            const response = await fetch(`https://nominatim.openstreetmap.org/search?format=json&q=${encodeURIComponent(addr)}&viewbox=${viewbox}&bounded=1`);
            const data = await response.json();

            if (data && data.length > 0) {
                setCoords({
                    lat: parseFloat(data[0].lat),
                    lon: parseFloat(data[0].lon)
                });
                setError(null);
            } else {
                // If bounded=1 filters everything out, data is empty
                setCoords(null);
                // Optional: Don't set hard error effectively blocking submit, but warn
            }
        } catch (err) {
            console.error("Geocoding failed:", err);
        } finally {
            setIsGeocoding(false);
        }
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setError(null);

        if (!selectedType) {
            setError("Veuillez sélectionner un type d'incident.");
            return;
        }

        if (!description.trim()) {
            setError("Une description est requise.");
            return;
        }

        // Basic Address Validation: Must start with a number (street number)
        const addressRegex = /^\d+\s+.+/;
        if (!addressRegex.test(address.trim())) {
            setError("L'adresse est invalide (format attendu: 'Numéro Nom de la rue').");
            return;
        }

        setIsLoading(true);

        try {
            // Sanitize inputs before submission
            const sanitizedDescription = sanitizeInput(description, 2000);
            const sanitizedAddress = sanitizeInput(address, 255) || "Adresse non précisée";

            await onSubmit({
                id_type_incident: selectedType,
                description: sanitizedDescription,
                adresse_sinistre: sanitizedAddress,
                latitude: coords?.lat || 45.7640,
                longitude: coords?.lon || 4.8357,
                statut: "En attente",
                heure_appel: (() => {
                    const date = new Date();
                    date.setHours(date.getHours() + 1);
                    return date.toISOString();
                })()
            });
            // Reset form
            setSelectedType(null);
            setDescription('');
            setAddress('');
            setCoords(null);
            onClose();
        } catch (err: unknown) {
            setError((err as Error).message || "Une erreur est survenue lors de la création.");
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <div className="fixed inset-0 z-[100] flex items-center justify-center px-4 sm:px-0">
            {/* Backdrop */}
            <div
                className="absolute inset-0 bg-slate-900/60 backdrop-blur-sm transition-opacity"
                onClick={onClose}
            />

            {/* Modal Content */}
            <div className="relative w-full max-w-2xl bg-[#0F172A] border border-slate-700 rounded-2xl shadow-2xl overflow-hidden animate-in fade-in zoom-in-95 duration-200">

                {/* Header */}
                <div className="bg-slate-800/50 px-6 py-4 border-b border-slate-700 flex items-center justify-between">
                    <div className="flex items-center gap-3">
                        <div className="h-10 w-10 rounded-xl bg-red-500/20 text-red-400 flex items-center justify-center border border-red-500/30">
                            <AlertTriangle className="h-6 w-6" />
                        </div>
                        <div>
                            <h3 className="text-lg font-bold text-white leading-tight">Nouveau Signalement</h3>
                            <p className="text-xs text-slate-400">Créer une nouvelle alerte d'incident</p>
                        </div>
                    </div>
                    <button
                        onClick={onClose}
                        className="text-slate-400 hover:text-white hover:bg-slate-700/50 p-2 rounded-full transition-colors"
                    >
                        <X className="h-5 w-5" />
                    </button>
                </div>

                {/* Form */}
                <form onSubmit={handleSubmit} className="p-6 space-y-6">

                    {error && (
                        <div className="bg-red-500/10 border border-red-500/20 rounded-lg p-3 flex items-center gap-3 text-sm text-red-200">
                            <AlertTriangle className="h-4 w-4 shrink-0" />
                            {error}
                        </div>
                    )}

                    {/* Step 1: Type Selection */}
                    <div className="space-y-3">
                        <label className="text-sm font-medium text-slate-300 ml-1">Type d'incident</label>
                        <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                            {INCIDENT_TYPES.map((type) => (
                                <button
                                    key={type.id}
                                    type="button"
                                    onClick={() => setSelectedType(type.id)}
                                    className={`
                                        relative overflow-hidden group flex flex-col items-start p-3 rounded-xl border transition-all text-left
                                        ${selectedType === type.id
                                            ? 'bg-indigo-600/20 border-indigo-500 text-white shadow-lg shadow-indigo-500/10'
                                            : 'bg-slate-800/50 border-slate-700 text-slate-400 hover:bg-slate-800 hover:border-slate-600 hover:text-slate-200'
                                        }
                                    `}
                                >
                                    <div className={`mb-2 w-full h-1 rounded-full ${type.color} opacity-80`} />
                                    <span className="font-semibold text-sm">{type.label}</span>
                                    <span className="text-[10px] opacity-60 mt-1">{type.code}</span>

                                    {selectedType === type.id && (
                                        <div className="absolute top-2 right-2 text-indigo-400">
                                            <CheckCircle2 className="h-4 w-4" />
                                        </div>
                                    )}
                                </button>
                            ))}
                        </div>
                    </div>

                    {/* Step 2: Description & Location */}
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        <div className="space-y-2">
                            <label className="text-sm font-medium text-slate-300 flex items-center gap-2">
                                <FileText className="h-4 w-4 text-slate-500" />
                                Description de l'alerte
                            </label>
                            <textarea
                                value={description}
                                onChange={(e) => setDescription(e.target.value)}
                                placeholder="Détails de l'incident (ex: Feu de poubelle propagé à un véhicule...)"
                                maxLength={2000}
                                className="w-full h-32 bg-slate-900/50 border border-slate-700 rounded-xl p-3 text-sm text-slate-200 placeholder:text-slate-600 focus:outline-none focus:ring-2 focus:ring-indigo-500/50 transition-all resize-none"
                            />
                        </div>

                        <div className="space-y-4">
                            <div className="space-y-2">
                                <label className="text-sm font-medium text-slate-300 flex items-center gap-2">
                                    <MapPin className="h-4 w-4 text-slate-500" />
                                    Localisation
                                    {isGeocoding && <Loader2 className="h-3 w-3 animate-spin text-indigo-400" />}
                                </label>
                                <input
                                    type="text"
                                    value={address}
                                    onChange={(e) => setAddress(e.target.value)}
                                    onBlur={() => geocodeAddress(address)}
                                    placeholder="Adresse complète (ex: 12 rue de la République Lyon)..."
                                    maxLength={255}
                                    className="w-full bg-slate-900/50 border border-slate-700 rounded-xl px-3 py-2.5 text-sm text-slate-200 placeholder:text-slate-600 focus:outline-none focus:ring-2 focus:ring-indigo-500/50 transition-all"
                                />
                            </div>

                            <div className="bg-slate-800/30 rounded-lg p-3 text-xs text-slate-500 border border-slate-700/50">
                                <p className="mb-2">Géolocalisation détectée :</p>
                                <div className="flex gap-2">
                                    <span className={`px-2 py-1 rounded transition-colors ${coords ? 'bg-indigo-500/20 text-indigo-300' : 'bg-slate-700/50'}`}>
                                        Lat: {coords ? coords.lat.toFixed(6) : '45.7640'}
                                    </span>
                                    <span className={`px-2 py-1 rounded transition-colors ${coords ? 'bg-indigo-500/20 text-indigo-300' : 'bg-slate-700/50'}`}>
                                        Lon: {coords ? coords.lon.toFixed(6) : '4.8357'}
                                    </span>
                                </div>
                                {!coords && !isGeocoding && address.length > 5 && (
                                    <p className="mt-1 text-[10px] text-red-400 italic">Adresse non trouvée dans la zone (Lyon).</p>
                                )}
                                {!coords && (address.length <= 5 || isGeocoding) && <p className="mt-1 text-[10px] text-slate-600 italic">Saisissez une adresse pour mettre à jour</p>}
                            </div>
                        </div>
                    </div>

                    {/* Footer Actions */}
                    <div className="pt-4 border-t border-slate-700 flex justify-end gap-3">
                        <button
                            type="button"
                            onClick={onClose}
                            className="px-4 py-2 text-sm font-medium text-slate-400 hover:text-white transition-colors"
                        >
                            Annuler
                        </button>
                        <button
                            type="submit"
                            disabled={isLoading}
                            className="flex items-center gap-2 bg-indigo-600 hover:bg-indigo-500 text-white px-6 py-2 rounded-xl text-sm font-semibold shadow-lg shadow-indigo-900/20 transition-all hover:scale-105 active:scale-95 disabled:opacity-50 disabled:pointer-events-none"
                        >
                            {isLoading ? (
                                <>
                                    <Loader2 className="h-4 w-4 animate-spin" />
                                    Création en cours...
                                </>
                            ) : (
                                <>
                                    <AlertTriangle className="h-4 w-4" />
                                    Confirmer l'alerte
                                </>
                            )}
                        </button>
                    </div>

                </form>
            </div>
        </div>
    );
}
