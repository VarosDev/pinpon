import { useState, useEffect } from 'react'
import { useKeycloak } from '@react-keycloak/web'
import { Loader2, Truck, ArrowRight, Check, LogOut } from "lucide-react"
import { useNavigate } from 'react-router-dom'
import { api } from '@/services/api'

export function TerrainSelectionPage() {
    const { keycloak, initialized } = useKeycloak()
    const navigate = useNavigate()
    const [vehicles, setVehicles] = useState<any[]>([])
    const [isLoading, setIsLoading] = useState(false)
    const [selectedVehiculeId, setSelectedVehiculeId] = useState<number | null>(null)

    useEffect(() => {
        // Redirect to login if not authenticated
        if (initialized && !keycloak.authenticated) {
            keycloak.login()
        }
    }, [initialized, keycloak])

    useEffect(() => {
        const fetchVehicles = async () => {
            if (!keycloak.token) return;
            setIsLoading(true);
            try {
                const data = await api.fetchVehicles(keycloak.token);
                setVehicles(data);
            } catch (error) {
                console.error("Failed to fetch vehicles", error);
            } finally {
                setIsLoading(false);
            }
        };

        if (keycloak.authenticated) {
            fetchVehicles();
        }
    }, [keycloak.authenticated, keycloak.token]);

    const handleConfirm = () => {
        if (selectedVehiculeId) {
            localStorage.setItem('pinpon_terrain_vehicule_id', selectedVehiculeId.toString());
            navigate('/terrain/view');
        }
    };

    if (!initialized || !keycloak.authenticated) {
        return (
            <div className="flex min-h-screen items-center justify-center bg-[#0F172A] text-white">
                <Loader2 className="animate-spin h-8 w-8" />
            </div>
        );
    }

    return (
        <div className="min-h-screen bg-[#0F172A] text-slate-100 p-6 flex flex-col items-center justify-center">
            <div className="w-full max-w-md space-y-6">
                <div className="text-center space-y-2">
                    <div className="inline-flex items-center justify-center h-16 w-16 rounded-2xl bg-indigo-600 shadow-xl shadow-indigo-500/20 mb-4">
                        <Truck className="h-8 w-8 text-white" />
                    </div>
                    <h1 className="text-2xl font-bold tracking-tight">Identification Véhicule</h1>
                    <p className="text-slate-400">Sélectionnez le véhicule que vous occupez pour accéder à la vue terrain.</p>
                </div>

                <div className="bg-slate-800/50 border border-slate-700 rounded-xl p-4 max-h-[400px] overflow-y-auto custom-scrollbar space-y-2">
                    {isLoading ? (
                        <div className="flex justify-center p-8">
                            <Loader2 className="animate-spin h-6 w-6 text-indigo-500" />
                        </div>
                    ) : (
                        vehicles.map((vehicule) => (
                            <button
                                key={vehicule.id_vehicule}
                                onClick={() => setSelectedVehiculeId(vehicule.id_vehicule)}
                                className={`w-full flex items-center justify-between p-3 rounded-lg border transition-all ${selectedVehiculeId === vehicule.id_vehicule
                                    ? "bg-indigo-600 border-indigo-500 shadow-lg shadow-indigo-900/40"
                                    : "bg-slate-800 border-slate-700 hover:border-slate-600 hover:bg-slate-750"
                                    }`}
                            >
                                <span className="font-mono font-medium">{vehicule.immatriculation} // {vehicule.id_vehicule}</span>
                                {selectedVehiculeId === vehicule.id_vehicule && (
                                    <Check className="h-4 w-4 text-white" />
                                )}
                            </button>
                        ))
                    )}
                </div>

                <button
                    disabled={!selectedVehiculeId}
                    onClick={handleConfirm}
                    className="w-full py-3.5 rounded-xl bg-white text-slate-900 font-bold text-sm tracking-wide shadow-lg hover:bg-slate-50 disabled:opacity-50 disabled:cursor-not-allowed transition-all flex items-center justify-center gap-2"
                >
                    Accéder au terrain
                    <ArrowRight className="h-4 w-4" />
                </button>

                <div className="pt-4 flex justify-center">
                    <button
                        onClick={() => keycloak.logout({ redirectUri: window.location.origin })}
                        className="text-slate-500 hover:text-white text-sm font-medium transition-colors flex items-center gap-2"
                    >
                        <LogOut className="h-4 w-4" />
                        Se déconnecter
                    </button>
                </div>
            </div>
        </div>
    )
}
