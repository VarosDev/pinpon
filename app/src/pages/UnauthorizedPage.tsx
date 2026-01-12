import { useNavigate } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';

export function UnauthorizedPage() {
    const navigate = useNavigate();

    return (
        <div className="flex min-h-screen items-center justify-center bg-[#0F172A]">
            <div className="max-w-md w-full bg-slate-800/50 p-8 rounded-2xl border border-slate-700/50 text-center backdrop-blur-sm">
                <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-full bg-red-500/10 mb-6">
                    <ShieldAlert className="h-8 w-8 text-red-500" />
                </div>
                <h1 className="text-2xl font-bold text-white mb-2">Accès Non Autorisé</h1>
                <p className="text-slate-400 mb-8">
                    Vous n'avez pas les permissions nécessaires pour accéder à cette page. Veuillez contacter votre administrateur.
                </p>
                <div className="flex flex-col gap-3">
                    <button
                        onClick={() => navigate(-1)}
                        className="w-full py-2.5 px-4 bg-slate-700 hover:bg-slate-600 text-white rounded-lg transition-colors font-medium border border-slate-600"
                    >
                        Retour
                    </button>
                    <button
                        onClick={() => navigate('/')}
                        className="w-full py-2.5 px-4 bg-indigo-600 hover:bg-indigo-500 text-white rounded-lg transition-colors font-medium shadow-lg shadow-indigo-900/20"
                    >
                        Retour à l'accueil
                    </button>
                </div>
            </div>
        </div>
    );
}
