
const API_URL = 'http://localhost:8000/api';

export const adminApi = {
    // Generic Fetcher
    getAll: async (resource: string, token: string) => {
        const response = await fetch(`${API_URL}/${resource}`, {
            headers: { Authorization: `Bearer ${token}` }
        });
        if (!response.ok) throw new Error(`Failed to fetch ${resource}`);
        return response.json();
    },

    getOne: async (resource: string, id: number, token: string) => {
        const response = await fetch(`${API_URL}/${resource}/${id}`, {
            headers: { Authorization: `Bearer ${token}` }
        });
        if (!response.ok) throw new Error(`Failed to fetch ${resource} ${id}`);
        return response.json();
    },

    create: async (resource: string, data: any, token: string) => {
        const response = await fetch(`${API_URL}/${resource}`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                Authorization: `Bearer ${token}`
            },
            body: JSON.stringify(data)
        });
        if (!response.ok) {
            const error = await response.json().catch(() => ({}));
            throw new Error(error.detail || `Failed to create ${resource}`);
        }
        return response.json();
    },

    update: async (resource: string, id: number, data: any, token: string) => {
        const response = await fetch(`${API_URL}/${resource}/${id}`, {
            method: 'PUT',
            headers: {
                'Content-Type': 'application/json',
                Authorization: `Bearer ${token}`
            },
            body: JSON.stringify(data)
        });
        if (!response.ok) {
            const error = await response.json().catch(() => ({}));
            throw new Error(error.detail || `Failed to update ${resource}`);
        }
        return response.json();
    },

    delete: async (resource: string, id: number, token: string) => {
        const response = await fetch(`${API_URL}/${resource}/${id}`, {
            method: 'DELETE',
            headers: { Authorization: `Bearer ${token}` }
        });
        if (!response.ok) {
            const error = await response.json().catch(() => ({}));
            throw new Error(error.detail || `Failed to delete ${resource}`);
        }
        return true;
    }
};
