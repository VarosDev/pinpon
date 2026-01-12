import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useKeycloak } from '@react-keycloak/web';
import { Monitor, Map, ShieldAlert, LogOut } from 'lucide-react';

export function HomePage() {
    const { keycloak } = useKeycloak();
    const navigate = useNavigate();

    const hasQG = keycloak.hasResourceRole('acces_qg');
    const hasTerrain = keycloak.hasResourceRole('acces_terrain');

    useEffect(() => {
        // Auto-redirect if only one role is present
        if (hasQG && !hasTerrain) {
            navigate('/qg');
        } else if (!hasQG && hasTerrain) {
            navigate('/terrain');
        }
    }, [hasQG, hasTerrain, navigate]);

    if (!hasQG && !hasTerrain) {
        return (
            <div className="flex min-h-screen items-center justify-center bg-[#0F172A]">
                <div className="max-w-md w-full bg-slate-800/50 p-8 rounded-2xl border border-slate-700/50 text-center backdrop-blur-sm">
                    <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-full bg-red-500/10 mb-6">
                        <ShieldAlert className="h-8 w-8 text-red-500" />
                    </div>
                    <h1 className="text-2xl font-bold text-white mb-2">Accès Limité</h1>
                    <p className="text-slate-400 mb-8">
                        Votre compte n'a aucun rôle assigné. Veuillez contacter l'administrateur.
                    </p>
                    <button
                        onClick={() => keycloak.logout({ redirectUri: window.location.origin })}
                        className="w-full py-2.5 px-4 bg-slate-700 hover:bg-slate-600 text-white rounded-lg transition-colors font-medium border border-slate-600 flex items-center justify-center gap-2"
                    >
                        <LogOut className="h-4 w-4" /> Déconnexion
                    </button>
                </div>
            </div>
        );
    }

    return (
        <div className="min-h-screen bg-[#0F172A] flex flex-col items-center justify-center p-4 relative overflow-hidden">
            {/* Background Ambience */}
            <div className="absolute top-0 left-0 w-full h-full overflow-hidden z-0 pointer-events-none">
                <div className="absolute top-0 left-1/4 w-[500px] h-[500px] bg-indigo-500/10 rounded-full blur-[100px]"></div>
                <div className="absolute bottom-0 right-1/4 w-[500px] h-[500px] bg-purple-500/10 rounded-full blur-[100px]"></div>
            </div>

            <div className="max-w-4xl w-full relative z-10">
                <div className="text-center mb-12">
                    <h1 className="text-4xl md:text-5xl font-bold text-white mb-4 tracking-tight">
                        Bienvenue sur <span className="text-transparent bg-clip-text bg-gradient-to-r from-indigo-400 to-purple-400">PinPon</span>
                    </h1>
                    <p className="text-slate-400 text-lg">Sélectionnez votre interface de travail</p>
                </div>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-6 max-w-2xl mx-auto">
                    {/* QG Option */}
                    <button
                        onClick={() => navigate('/qg')}
                        disabled={!hasQG}
                        className={`group relative p-8 rounded-2xl border transition-all duration-300 ${hasQG
                            ? 'bg-slate-800/40 border-slate-700 hover:bg-slate-800/60 hover:border-indigo-500/50 hover:shadow-2xl hover:shadow-indigo-500/10 cursor-pointer'
                            : 'bg-slate-900/40 border-slate-800 opacity-50 cursor-not-allowed'
                            }`}
                    >
                        <div className="flex flex-col items-center text-center">
                            <div className={`h-16 w-16 rounded-2xl flex items-center justify-center mb-6 transition-colors ${hasQG ? 'bg-indigo-500/10 text-indigo-400 group-hover:bg-indigo-500 group-hover:text-white' : 'bg-slate-800 text-slate-600'
                                }`}>
                                <Monitor className="h-8 w-8" />
                            </div>
                            <h2 className="text-xl font-semibold text-white mb-2">PC Opérations (QG)</h2>
                            <p className="text-sm text-slate-400">
                                Gestion centralisée des incidents, supervision des moyens et statistiques.
                            </p>
                            {!hasQG && (
                                <span className="mt-4 inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-slate-800 text-slate-500">
                                    Non autorisé
                                </span>
                            )}
                        </div>
                    </button>

                    {/* Terrain Option */}
                    <button
                        onClick={() => navigate('/terrain')}
                        disabled={!hasTerrain}
                        className={`group relative p-8 rounded-2xl border transition-all duration-300 ${hasTerrain
                            ? 'bg-slate-800/40 border-slate-700 hover:bg-slate-800/60 hover:border-emerald-500/50 hover:shadow-2xl hover:shadow-emerald-500/10 cursor-pointer'
                            : 'bg-slate-900/40 border-slate-800 opacity-50 cursor-not-allowed'
                            }`}
                    >
                        <div className="flex flex-col items-center text-center">
                            <div className={`h-16 w-16 rounded-2xl flex items-center justify-center mb-6 transition-colors ${hasTerrain ? 'bg-emerald-500/10 text-emerald-400 group-hover:bg-emerald-500 group-hover:text-white' : 'bg-slate-800 text-slate-600'
                                }`}>
                                <Map className="h-8 w-8" />
                            </div>
                            <h2 className="text-xl font-semibold text-white mb-2">Interface Terrain</h2>
                            <p className="text-sm text-slate-400">
                                Vue cartographique tactique et outils pour les équipes engagées.
                            </p>
                            {!hasTerrain && (
                                <span className="mt-4 inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-slate-800 text-slate-500">
                                    Non autorisé
                                </span>
                            )}
                        </div>
                    </button>
                </div>

                <div className="mt-12 text-center">
                    <button
                        onClick={() => keycloak.logout({ redirectUri: window.location.origin })}
                        className="text-slate-500 hover:text-white text-sm font-medium transition-colors flex items-center justify-center gap-2 mx-auto"
                    >
                        <LogOut className="h-4 w-4" /> Se déconnecter
                    </button>
                </div>
            </div>
        </div>
    );
}
