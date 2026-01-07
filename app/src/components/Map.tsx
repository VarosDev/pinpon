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
}

export function Map({ incidents }: MapProps) {
    const lyonPosition: [number, number] = [45.764043, 4.835659]; // Lyon center

    return (
        <div className="h-full w-full overflow-hidden rounded-3xl border border-slate-700/50 shadow-2xl relative z-0">
            <MapContainer
                center={lyonPosition}
                zoom={13}
                scrollWheelZoom={true}
                className="h-full w-full bg-[#1e293b]" // Slate 800 background fallback
            >
                <TileLayer
                    attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                    url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                />

                {incidents && incidents.map((incident) => (
                    incident.latitude && incident.longitude ? (
                        <Marker
                            key={incident.id_incident}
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
            </MapContainer>
        </div>
    );
}
