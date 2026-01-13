export interface Incident {
    id_incident: number;
    description: string;
    adresse_sinistre: string;
    heure_appel: string;
    id_type_incident: number;
    statut: string;
    latitude: number;
    longitude: number;
    statut_intervention?: string;
}

export interface Vehicle {
    id_vehicule: number;
    immatriculation: string;
    statut: string;
    latitude?: number;
    longitude?: number;
    id_type_engin?: number;
    statut_intervention?: string;
}

const API_URL = 'http://localhost:8000/api';

export const api = {
    fetchIncidents: async (token: string | undefined): Promise<Incident[]> => {
        if (!token) throw new Error("No authorization token");

        const response = await fetch(`${API_URL}/incidents`, {
            cache: 'no-store',
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error(`Erreur HTTP: ${response.status} ${response.statusText}`);
        }

        return await response.json();
    },

    fetchVehicles: async (token: string | undefined): Promise<Vehicle[]> => {
        if (!token) throw new Error("No authorization token");

        // Removed status="Disponible" filter to fetch all vehicles as requested for map
        const response = await fetch(`${API_URL}/vehicules`, {
            cache: 'no-store',
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error(`Erreur HTTP: ${response.status} ${response.statusText}`);
        }

        return await response.json();
    },

    fetchCasernes: async (token: string | undefined): Promise<any[]> => {
        if (!token) throw new Error("No authorization token");

        const response = await fetch(`${API_URL}/casernes`, {
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error(`Erreur HTTP: ${response.status} ${response.statusText}`);
        }

        return await response.json();
    },

    fetchOngoingAlerts: async (token: string | undefined): Promise<Vehicle[]> => {
        if (!token) throw new Error("No authorization token");

        const response = await fetch(`${API_URL}/incidents?statut=En%20cours`, {
            cache: 'no-store',
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error(`Erreur HTTP: ${response.status} ${response.statusText}`);
        }

        return await response.json();
    },

    fetchNewAlerts: async (token: string | undefined): Promise<Vehicle[]> => {
        if (!token) throw new Error("No authorization token");

        const response = await fetch(`${API_URL}/incidents?statut=En%20attente`, {
            cache: 'no-store',
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error(`Erreur HTTP: ${response.status} ${response.statusText}`);
        }

        return await response.json();
    },

    createIncident: async (token: string | undefined, data: unknown): Promise<Incident> => {
        if (!token) throw new Error("No authorization token");

        const response = await fetch(`${API_URL}/incidents`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                Authorization: `Bearer ${token}`
            },
            body: JSON.stringify(data)
        });

        if (!response.ok) {
            const errorData = await response.json().catch(() => ({}));
            throw new Error(errorData.detail || `Erreur HTTP: ${response.status}`);
        }

        return await response.json();
    },

    fetchVehicleInterventions: async (token: string, vehiculeId: number) => {
        if (!token) throw new Error("No authorization token");
        const response = await fetch(`${API_URL}/vehicule-interventions?id_vehicule=${vehiculeId}`, {
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error(`Erreur HTTP: ${response.status} ${response.statusText}`);
        }

        return await response.json();
    },

    fetchInterventions: async (token: string, statut?: string, id_incident?: number): Promise<any[]> => {
        if (!token) throw new Error("No authorization token");
        const params = new URLSearchParams();
        if (statut) params.append('statut', statut);
        if (id_incident) params.append('id_incident', id_incident.toString());

        const response = await fetch(`${API_URL}/interventions?${params.toString()}`, {
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error(`Erreur HTTP: ${response.status} ${response.statusText}`);
        }

        return await response.json();
    },

    fetchIntervention: async (token: string, interventionId: number): Promise<any> => {
        if (!token) throw new Error("No authorization token");
        const response = await fetch(`${API_URL}/interventions/${interventionId}`, {
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error(`Erreur HTTP: ${response.status} ${response.statusText}`);
        }

        return await response.json();
    },

    updateIntervention: async (token: string, interventionId: number, data: unknown) => {
        if (!token) throw new Error("No authorization token");
        const response = await fetch(`${API_URL}/interventions/${interventionId}`, {
            method: 'PUT',
            headers: {
                'Content-Type': 'application/json',
                Authorization: `Bearer ${token}`
            },
            body: JSON.stringify(data)
        });

        if (!response.ok) {
            const errorData = await response.json().catch(() => ({}));
            throw new Error(errorData.detail || `Erreur HTTP: ${response.status}`);
        }

        return await response.json();
    },

    updateIncident: async (token: string, incidentId: number, data: unknown) => {
        if (!token) throw new Error("No authorization token");
        const response = await fetch(`${API_URL}/incidents/${incidentId}`, {
            method: 'PUT',
            headers: {
                'Content-Type': 'application/json',
                Authorization: `Bearer ${token}`
            },
            body: JSON.stringify(data)
        });

        if (!response.ok) {
            const errorData = await response.json().catch(() => ({}));
            throw new Error(errorData.detail || `Erreur HTTP: ${response.status}`);
        }

        return await response.json();
    },

    fetchVehiclesOnIncident: async (token: string, incidentId: number) => {
        if (!token) throw new Error("No authorization token");
        const response = await fetch(`${API_URL}/vehicule-interventions?id_intervention=${incidentId}`, {
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error(`Erreur HTTP: ${response.status} ${response.statusText}`);
        }

        return await response.json();
    },

    assignVehicleToIncident: async (token: string, vehicleId: number, incidentId: number) => {
        if (!token) throw new Error("No authorization token");
        const response = await fetch(`${API_URL}/vehicule-interventions`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                Authorization: `Bearer ${token}`
            },
            body: JSON.stringify({ id_vehicule: vehicleId, id_intervention: incidentId })
        });

        if (!response.ok) {
            const errorData = await response.json().catch(() => ({}));
            throw new Error(errorData.detail || `Erreur HTTP: ${response.status}`);
        }

        return await response.json();
    }
};
