import { MapContainer, TileLayer, Marker, Popup } from "react-leaflet";
import "leaflet/dist/leaflet.css";
import L from "leaflet";


// Fix for default Leaflet markers in React
// eslint-disable-next-line @typescript-eslint/no-explicit-any
delete (L.Icon.Default.prototype as any)._getIconUrl;
L.Icon.Default.mergeOptions({
    iconRetinaUrl: "https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-icon-2x.png",
    iconUrl: "https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-icon.png",
    shadowUrl: "https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-shadow.png",
});

interface Incident {
    latitude: number;
    longitude: number;
    description: string;
    id_incident: number;
    statut: string;
    adresse_sinistre: string;
}

interface MapProps {
    incidents: Incident[] | null;
    vehicles?: { id_vehicule: number; latitude?: number; longitude?: number; immatriculation: string }[] | null;
}

export function Map({ incidents, vehicles }: MapProps) {
    const lyonPosition: [number, number] = [45.764043, 4.835659]; // Lyon center
    const defaultPosition = lyonPosition;

    // Use a custom icon for vehicles (using CSS filter to change color or just a different marker)
    // For now, let's use the default marker but maybe we can add a popup distinction.

    // Create a red icon for vehicles to distinguish from incidents (which are blue by default)
    const vehicleIcon = new L.Icon({
        iconUrl: 'https://raw.githubusercontent.com/pointhi/leaflet-color-markers/master/img/markers/marker-icon-2x-red.png',
        shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-shadow.png',
        iconSize: [25, 41],
        iconAnchor: [12, 41],
        popupAnchor: [1, -34],
        shadowSize: [41, 41]
    });

    return (
        <div className="h-full w-full overflow-hidden rounded-3xl border border-slate-700/50 shadow-2xl relative z-0">
            <MapContainer
                center={defaultPosition}
                zoom={13}
                scrollWheelZoom={true}
                className="h-full w-full bg-[#1e293b]"
            >
                <TileLayer
                    attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                    url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                />

                {incidents && incidents.map((incident) => (
                    incident.latitude && incident.longitude ? (
                        <Marker
                            key={`inc-${incident.id_incident}`}
                            position={[incident.latitude, incident.longitude]}
                        >
                            <Popup>
                                <div className="p-1">
                                    <span className="font-bold block text-sm">{incident.statut}</span>
                                    <p className="text-xs m-0">{incident.description}</p>
                                    <p className="text-xs text-gray-500">{incident.adresse_sinistre}</p>
                                </div>
                            </Popup>
                        </Marker>
                    ) : null
                ))}

                {vehicles && vehicles.map((vehicule) => (
                    vehicule.latitude && vehicule.longitude ? (
                        <Marker
                            key={`veh-${vehicule.id_vehicule}`}
                            position={[vehicule.latitude, vehicule.longitude]}
                            icon={vehicleIcon}
                        >
                            <Popup>
                                <div className="p-1 text-slate-900">
                                    <span className="font-bold block text-sm">🚒 {vehicule.immatriculation}</span>
                                    {/* <p className="text-xs m-0">{vehicule.statut}</p> */}
                                </div>
                            </Popup>
                        </Marker>
                    ) : null
                ))}
            </MapContainer>
        </div>
    );
}
