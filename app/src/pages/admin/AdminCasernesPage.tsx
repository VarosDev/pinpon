import { useState, useEffect } from 'react';
import { useKeycloak } from '@react-keycloak/web';
import { AdminLayout } from '../../components/admin/AdminLayout';
import { AdminTable } from '../../components/admin/AdminTable';
import { AdminModal } from '../../components/admin/AdminModal';
import { adminApi } from '../../services/adminApi';
import { Plus, Search } from 'lucide-react';

interface Caserne {
    id_caserne: number;
    nom_caserne: string;
    adresse: string;
    ville: string;
    code_postal: string;
    latitude?: number;
    longitude?: number;
}

export function AdminCasernesPage() {
    const { keycloak } = useKeycloak();
    const [casernes, setCasernes] = useState<Caserne[]>([]);
    const [isLoading, setIsLoading] = useState(true);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [editingCaserne, setEditingCaserne] = useState<Caserne | null>(null);
    const [searchTerm, setSearchTerm] = useState('');
    const [formData, setFormData] = useState<Partial<Caserne>>({});

    const fetchCasernes = async () => {
        if (!keycloak.token) return;
        try {
            setIsLoading(true);
            const data = await adminApi.getAll('casernes', keycloak.token);
            setCasernes(data);
        } catch (error) {
            console.error(error);
            alert('Erreur lors du chargement des casernes');
        } finally {
            setIsLoading(false);
        }
    };

    useEffect(() => {
        fetchCasernes();
    }, [keycloak.token]);

    const handleSave = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!keycloak.token) return;

        try {
            if (editingCaserne) {
                await adminApi.update('casernes', editingCaserne.id_caserne, formData, keycloak.token);
            } else {
                await adminApi.create('casernes', formData, keycloak.token);
            }
            setIsModalOpen(false);
            fetchCasernes();
        } catch (error) {
            console.error(error);
            alert('Erreur lors de la sauvegarde');
        }
    };

    const handleDelete = async (caserne: Caserne) => {
        if (!keycloak.token || !window.confirm('Êtes-vous sûr de vouloir supprimer cette caserne ?')) return;

        try {
            await adminApi.delete('casernes', caserne.id_caserne, keycloak.token);
            fetchCasernes();
        } catch (error) {
            console.error(error);
            alert('Erreur lors de la suppression');
        }
    };

    const openModal = (caserne?: Caserne) => {
        setEditingCaserne(caserne || null);
        setFormData(caserne || {});
        setIsModalOpen(true);
    };

    const filteredCasernes = casernes.filter(c =>
        c.nom_caserne.toLowerCase().includes(searchTerm.toLowerCase()) ||
        c.ville.toLowerCase().includes(searchTerm.toLowerCase())
    );

    return (
        <AdminLayout>
            <div className="space-y-6">
                <div className="flex items-center justify-between">
                    <div>
                        <h1 className="text-2xl font-bold text-slate-200">Casernes</h1>
                        <p className="text-slate-400">Gérez les infrastructures.</p>
                    </div>
                    <button
                        onClick={() => openModal()}
                        className="bg-indigo-600 hover:bg-indigo-500 text-white px-4 py-2 rounded-lg flex items-center gap-2 text-sm font-medium transition-colors"
                    >
                        <Plus className="h-4 w-4" /> Nouvelle caserne
                    </button>
                </div>

                <div className="relative">
                    <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-500" />
                    <input
                        type="text"
                        placeholder="Rechercher une caserne..."
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                        className="w-full bg-slate-900 border border-slate-700 rounded-lg pl-10 pr-4 py-2 text-slate-200 focus:outline-none focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500"
                    />
                </div>

                <AdminTable
                    data={filteredCasernes}
                    isLoading={isLoading}
                    onEdit={openModal}
                    onDelete={handleDelete}
                    columns={[
                        { header: 'ID', accessor: 'id_caserne', className: 'w-16' },
                        { header: 'Nom', accessor: 'nom_caserne', className: 'font-medium text-white' },
                        { header: 'Ville', accessor: 'ville' },
                        { header: 'Code Postal', accessor: 'code_postal' },
                        { header: 'Adresse', accessor: 'adresse' },
                    ]}
                />

                <AdminModal
                    isOpen={isModalOpen}
                    onClose={() => setIsModalOpen(false)}
                    title={editingCaserne ? 'Modifier la caserne' : 'Nouvelle caserne'}
                >
                    <form onSubmit={handleSave} className="space-y-4">
                        <div>
                            <label className="block text-sm font-medium text-slate-400 mb-1">Nom de la caserne</label>
                            <input
                                required
                                type="text"
                                className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                value={formData.nom_caserne || ''}
                                onChange={e => setFormData({ ...formData, nom_caserne: e.target.value })}
                            />
                        </div>

                        <div className="grid grid-cols-2 gap-4">
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">Ville</label>
                                <input
                                    required
                                    type="text"
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.ville || ''}
                                    onChange={e => setFormData({ ...formData, ville: e.target.value })}
                                />
                            </div>
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">Code Postal</label>
                                <input
                                    required
                                    type="text"
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.code_postal || ''}
                                    onChange={e => setFormData({ ...formData, code_postal: e.target.value })}
                                />
                            </div>
                        </div>

                        <div>
                            <label className="block text-sm font-medium text-slate-400 mb-1">Adresse</label>
                            <input
                                type="text"
                                className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                value={formData.adresse || ''}
                                onChange={e => setFormData({ ...formData, adresse: e.target.value })}
                            />
                        </div>

                        <div className="grid grid-cols-2 gap-4">
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">Latitude</label>
                                <input
                                    type="number"
                                    step="any"
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.latitude || ''}
                                    onChange={e => setFormData({ ...formData, latitude: parseFloat(e.target.value) || 0 })}
                                />
                            </div>
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">Longitude</label>
                                <input
                                    type="number"
                                    step="any"
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.longitude || ''}
                                    onChange={e => setFormData({ ...formData, longitude: parseFloat(e.target.value) || 0 })}
                                />
                            </div>
                        </div>

                        <div className="flex justify-end gap-3 mt-6">
                            <button
                                type="button"
                                onClick={() => setIsModalOpen(false)}
                                className="px-4 py-2 text-slate-300 hover:text-white hover:bg-slate-800 rounded transition-colors"
                            >
                                Annuler
                            </button>
                            <button
                                type="submit"
                                className="px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white rounded transition-colors font-medium"
                            >
                                Enregistrer
                            </button>
                        </div>
                    </form>
                </AdminModal>
            </div>
        </AdminLayout>
    );
}
