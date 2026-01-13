import { useState, useEffect } from 'react';
import { useKeycloak } from '@react-keycloak/web';
import { AdminLayout } from '../../components/admin/AdminLayout';
import { AdminTable } from '../../components/admin/AdminTable';
import { AdminModal } from '../../components/admin/AdminModal';
import { adminApi } from '../../services/adminApi';
import { Plus, Search } from 'lucide-react';

interface Brigade {
    id_brigade: number;
    nom_equipe: string;
    chef_de_brigade: string;
    id_caserne: number;
    caserne?: { nom_caserne: string };
    telephone: string;
    statut: string;
}

export function AdminBrigadesPage() {
    const { keycloak } = useKeycloak();
    const [brigades, setBrigades] = useState<Brigade[]>([]);
    const [isLoading, setIsLoading] = useState(true);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [editingBrigade, setEditingBrigade] = useState<Brigade | null>(null);
    const [searchTerm, setSearchTerm] = useState('');
    const [formData, setFormData] = useState<Partial<Brigade>>({});

    const fetchBrigades = async () => {
        if (!keycloak.token) return;
        try {
            setIsLoading(true);
            const data = await adminApi.getAll('brigades', keycloak.token);
            setBrigades(data);
        } catch (error) {
            console.error(error);
            alert('Erreur lors du chargement des brigades');
        } finally {
            setIsLoading(false);
        }
    };

    useEffect(() => {
        fetchBrigades();
    }, [keycloak.token]);

    const handleSave = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!keycloak.token) return;

        try {
            if (editingBrigade) {
                await adminApi.update('brigades', editingBrigade.id_brigade, formData, keycloak.token);
            } else {
                await adminApi.create('brigades', formData, keycloak.token);
            }
            setIsModalOpen(false);
            fetchBrigades();
        } catch (error) {
            console.error(error);
            alert('Erreur lors de la sauvegarde');
        }
    };

    const handleDelete = async (brigade: Brigade) => {
        if (!keycloak.token || !window.confirm('Êtes-vous sûr de vouloir supprimer cette brigade ?')) return;

        try {
            await adminApi.delete('brigades', brigade.id_brigade, keycloak.token);
            fetchBrigades();
        } catch (error) {
            console.error(error);
            alert('Erreur lors de la suppression');
        }
    };

    const openModal = (brigade?: Brigade) => {
        setEditingBrigade(brigade || null);
        setFormData(brigade || { statut: 'Opérationnelle' });
        setIsModalOpen(true);
    };

    const filteredBrigades = brigades.filter(b =>
        b.nom_equipe.toLowerCase().includes(searchTerm.toLowerCase()) ||
        b.chef_de_brigade.toLowerCase().includes(searchTerm.toLowerCase())
    );

    return (
        <AdminLayout>
            <div className="space-y-6">
                <div className="flex items-center justify-between">
                    <div>
                        <h1 className="text-2xl font-bold text-slate-200">Brigades</h1>
                        <p className="text-slate-400">Gérez les équipes.</p>
                    </div>
                    <button
                        onClick={() => openModal()}
                        className="bg-indigo-600 hover:bg-indigo-500 text-white px-4 py-2 rounded-lg flex items-center gap-2 text-sm font-medium transition-colors"
                    >
                        <Plus className="h-4 w-4" /> Nouvelle brigade
                    </button>
                </div>

                <div className="relative">
                    <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-500" />
                    <input
                        type="text"
                        placeholder="Rechercher une brigade..."
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                        className="w-full bg-slate-900 border border-slate-700 rounded-lg pl-10 pr-4 py-2 text-slate-200 focus:outline-none focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500"
                    />
                </div>

                <AdminTable
                    data={filteredBrigades}
                    isLoading={isLoading}
                    onEdit={openModal}
                    onDelete={handleDelete}
                    columns={[
                        { header: 'ID', accessor: 'id_brigade', className: 'w-16' },
                        { header: 'Nom Équipe', accessor: 'nom_equipe', className: 'font-medium text-white' },
                        { header: 'Chef', accessor: 'chef_de_brigade' },
                        { header: 'Caserne', accessor: (b) => b.caserne?.nom_caserne || `ID: ${b.id_caserne}` },
                        { header: 'Téléphone', accessor: 'telephone' },
                        { header: 'Statut', accessor: 'statut' },
                    ]}
                />

                <AdminModal
                    isOpen={isModalOpen}
                    onClose={() => setIsModalOpen(false)}
                    title={editingBrigade ? 'Modifier la brigade' : 'Nouvelle brigade'}
                >
                    <form onSubmit={handleSave} className="space-y-4">
                        <div>
                            <label className="block text-sm font-medium text-slate-400 mb-1">Nom de l'équipe</label>
                            <input
                                required
                                type="text"
                                className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                value={formData.nom_equipe || ''}
                                onChange={e => setFormData({ ...formData, nom_equipe: e.target.value })}
                            />
                        </div>

                        <div className="grid grid-cols-2 gap-4">
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">Chef de brigade</label>
                                <input
                                    required
                                    type="text"
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.chef_de_brigade || ''}
                                    onChange={e => setFormData({ ...formData, chef_de_brigade: e.target.value })}
                                />
                            </div>
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">Téléphone</label>
                                <input
                                    type="text"
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.telephone || ''}
                                    onChange={e => setFormData({ ...formData, telephone: e.target.value })}
                                />
                            </div>
                        </div>

                        <div className="grid grid-cols-2 gap-4">
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">ID Caserne</label>
                                <input
                                    required
                                    type="number"
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.id_caserne || ''}
                                    onChange={e => setFormData({ ...formData, id_caserne: parseInt(e.target.value) || 0 })}
                                />
                            </div>
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">Statut</label>
                                <select
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.statut || 'Opérationnelle'}
                                    onChange={e => setFormData({ ...formData, statut: e.target.value })}
                                >
                                    <option value="Opérationnelle">Opérationnelle</option>
                                    <option value="Repos">Repos</option>
                                    <option value="Indisponible">Indisponible</option>
                                </select>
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
