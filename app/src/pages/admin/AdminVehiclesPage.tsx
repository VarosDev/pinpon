import { useState, useEffect } from 'react';
import { useKeycloak } from '@react-keycloak/web';
import { AdminLayout } from '../../components/admin/AdminLayout';
import { AdminTable } from '../../components/admin/AdminTable';
import { AdminModal } from '../../components/admin/AdminModal';
import { adminApi } from '../../services/adminApi';
import { Plus, Search } from 'lucide-react';

interface Vehicule {
    id_vehicule: number;
    immatriculation: string;
    type_engin?: { nom_type: string };
    caserne?: { nom_caserne: string };
    brigade?: { nom_equipe: string };
    statut: string;
    id_type_engin?: number;
    id_caserne?: number;
    id_brigade?: number;
    capacite?: number;
    vitesse_max?: number;
    autonomie_carburant?: number;
}

export function AdminVehiclesPage() {
    const { keycloak } = useKeycloak();
    const [vehicles, setVehicles] = useState<Vehicule[]>([]);
    const [isLoading, setIsLoading] = useState(true);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [editingVehicle, setEditingVehicle] = useState<Vehicule | null>(null);
    const [searchTerm, setSearchTerm] = useState('');

    // Form states
    const [formData, setFormData] = useState<Partial<Vehicule>>({});

    const fetchVehicles = async () => {
        if (!keycloak.token) return;
        try {
            setIsLoading(true);
            const data = await adminApi.getAll('vehicules', keycloak.token);
            setVehicles(data);
        } catch (error) {
            console.error(error);
            alert('Erreur lors du chargement des véhicules');
        } finally {
            setIsLoading(false);
        }
    };

    useEffect(() => {
        fetchVehicles();
    }, [keycloak.token]);

    const handleSave = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!keycloak.token) return;

        try {
            if (editingVehicle) {
                await adminApi.update('vehicules', editingVehicle.id_vehicule, formData, keycloak.token);
            } else {
                await adminApi.create('vehicules', formData, keycloak.token);
            }
            setIsModalOpen(false);
            fetchVehicles();
        } catch (error) {
            console.error(error);
            alert('Erreur lors de la sauvegarde');
        }
    };

    const handleDelete = async (vehicle: Vehicule) => {
        if (!keycloak.token || !window.confirm('Êtes-vous sûr de vouloir supprimer ce véhicule ?')) return;

        try {
            await adminApi.delete('vehicules', vehicle.id_vehicule, keycloak.token);
            fetchVehicles();
        } catch (error) {
            console.error(error);
            alert('Erreur lors de la suppression');
        }
    };

    const openModal = (vehicle?: Vehicule) => {
        setEditingVehicle(vehicle || null);
        setFormData(vehicle || { statut: 'Disponible' }); // Default values
        setIsModalOpen(true);
    };

    const filteredVehicles = vehicles.filter(v =>
        v.immatriculation.toLowerCase().includes(searchTerm.toLowerCase()) ||
        v.type_engin?.nom_type.toLowerCase().includes(searchTerm.toLowerCase()) ||
        v.caserne?.nom_caserne.toLowerCase().includes(searchTerm.toLowerCase())
    );

    return (
        <AdminLayout>
            <div className="space-y-6">
                <div className="flex items-center justify-between">
                    <div>
                        <h1 className="text-2xl font-bold text-slate-200">Véhicules</h1>
                        <p className="text-slate-400">Gérez la flotte de véhicules.</p>
                    </div>
                    <button
                        onClick={() => openModal()}
                        className="bg-indigo-600 hover:bg-indigo-500 text-white px-4 py-2 rounded-lg flex items-center gap-2 text-sm font-medium transition-colors"
                    >
                        <Plus className="h-4 w-4" /> Nouveau véhicule
                    </button>
                </div>

                {/* Search Bar */}
                <div className="relative">
                    <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-500" />
                    <input
                        type="text"
                        placeholder="Rechercher un véhicule..."
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                        className="w-full bg-slate-900 border border-slate-700 rounded-lg pl-10 pr-4 py-2 text-slate-200 focus:outline-none focus:border-indigo-500 focus:ring-1 focus:ring-indigo-500"
                    />
                </div>

                <AdminTable
                    data={filteredVehicles}
                    isLoading={isLoading}
                    onEdit={openModal}
                    onDelete={handleDelete}
                    columns={[
                        { header: 'ID', accessor: 'id_vehicule', className: 'w-16' },
                        { header: 'Immatriculation', accessor: 'immatriculation', className: 'font-medium text-white' },
                        { header: 'Type', accessor: (v) => v.type_engin?.nom_type || 'N/A' },
                        { header: 'Caserne', accessor: (v) => v.caserne?.nom_caserne || 'N/A' },
                        { header: 'Brigade', accessor: (v) => v.brigade?.nom_equipe || 'N/A' },
                        {
                            header: 'Statut',
                            accessor: (v) => (
                                <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${v.statut === 'Disponible' ? 'bg-emerald-500/10 text-emerald-500' :
                                    v.statut === 'En Intervention' ? 'bg-red-500/10 text-red-500' :
                                        'bg-slate-500/10 text-slate-500'
                                    }`}>
                                    {v.statut}
                                </span>
                            )
                        },
                    ]}
                />

                <AdminModal
                    isOpen={isModalOpen}
                    onClose={() => setIsModalOpen(false)}
                    title={editingVehicle ? 'Modifier le véhicule' : 'Nouveau véhicule'}
                >
                    <form onSubmit={handleSave} className="space-y-4">
                        <div>
                            <label className="block text-sm font-medium text-slate-400 mb-1">Immatriculation</label>
                            <input
                                required
                                type="text"
                                className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                value={formData.immatriculation || ''}
                                onChange={e => setFormData({ ...formData, immatriculation: e.target.value })}
                            />
                        </div>

                        <div className="grid grid-cols-2 gap-4">
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">ID Type Engin</label>
                                <input
                                    type="number"
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.id_type_engin || ''}
                                    onChange={e => setFormData({ ...formData, id_type_engin: parseInt(e.target.value) || 0 })}
                                />
                            </div>
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">Statut</label>
                                <select
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.statut || 'Disponible'}
                                    onChange={e => setFormData({ ...formData, statut: e.target.value })}
                                >
                                    <option value="Disponible">Disponible</option>
                                    <option value="En Maintenance">En Maintenance</option>
                                    <option value="Hors Service">Hors Service</option>
                                </select>
                            </div>
                        </div>

                        <div className="grid grid-cols-2 gap-4">
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">ID Caserne</label>
                                <input
                                    type="number"
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.id_caserne || ''}
                                    onChange={e => setFormData({ ...formData, id_caserne: parseInt(e.target.value) || undefined })}
                                />
                            </div>
                            <div>
                                <label className="block text-sm font-medium text-slate-400 mb-1">ID Brigade</label>
                                <input
                                    type="number"
                                    className="w-full bg-slate-800 border border-slate-700 rounded px-3 py-2 text-white focus:outline-none focus:border-indigo-500"
                                    value={formData.id_brigade || ''}
                                    onChange={e => setFormData({ ...formData, id_brigade: parseInt(e.target.value) || undefined })}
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
