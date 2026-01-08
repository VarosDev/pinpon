import { MapContainer, TileLayer, Marker, Popup } from "react-leaflet";
import "leaflet/dist/leaflet.css";
import L from "leaflet";
import { useEffect } from "react";
import { useMap } from "react-leaflet";

import type { Incident } from "../services/api";

// Fix icons
delete (L.Icon.Default.prototype as any)._getIconUrl;
L.Icon.Default.mergeOptions({
    iconRetinaUrl: "https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-icon-2x.png",
    iconUrl: "https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-icon.png",
    shadowUrl: "https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.7.1/images/marker-shadow.png",
});

interface TerrainMapProps {
    incident: Incident | null;
}

// Component to recurse and fit bounds or fly to
function MapController({ center }: { center: [number, number] }) {
    const map = useMap();
    useEffect(() => {
        if (center) {
            map.flyTo(center, 15);
        }
    }, [center, map]);
    return null;
}

export function TerrainMap({ incident }: TerrainMapProps) {
    // Default to Lyon if no coords (shouldn't happen given logic)
    const position: [number, number] =
        (incident && incident.latitude && incident.longitude)
            ? [incident.latitude, incident.longitude]
            : [45.764043, 4.835659];

    return (
        <div className="absolute inset-0 z-0">
            <MapContainer
                key={incident ? incident.id_incident : 'default'} // Force remount on incident change
                center={position}
                zoom={13}
                style={{ height: "100%", width: "100%" }}
            >
                <TileLayer
                    attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                    url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                />

                {incident && incident.latitude && incident.longitude && (
                    <Marker position={[incident.latitude, incident.longitude]}>
                        <Popup>
                            <div className="p-1 text-slate-900">
                                <strong>{incident.description}</strong>
                                <br />
                                {incident.adresse_sinistre}
                            </div>
                        </Popup>
                    </Marker>
                )}

                <MapController center={position} />
            </MapContainer>
        </div>
    );
}
