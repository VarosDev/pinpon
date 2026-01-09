import { MapContainer, TileLayer, Marker, Popup, useMap } from "react-leaflet";
import { useEffect, useRef } from "react";
import MarkerClusterGroup from "./MarkerCluster";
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
    id_type_incident: number;
}

interface MapProps {
    incidents: Incident[] | null;
    casernes?: Caserne[] | null;
    vehicules?: Vehicle[] | null;
    selectedIncident?: Incident | null;
    selectedVehicle?: Vehicle | null;
}

interface Caserne {
    id_caserne: number;
    nom_caserne: string;
    latitude: number;
    longitude: number;
}

interface Vehicle {
    id_vehicule: number;
    immatriculation: string;
    latitude?: number;
    longitude?: number;
    statut: string;
    id_type_engin?: number;
    statut_intervention?: string;
}

// Controller component to handle map animations
function MapController({ center, zoom }: { center: [number, number]; zoom: number }) {
    const map = useMap();

    useEffect(() => {
        if (center) {
            map.flyTo(center, zoom, {
                animate: true,
                duration: 1.5, // Smooth animation duration
            });
        }
    }, [center, zoom, map]); // Added explicit dependencies

    return null;
}



export function Map({ incidents, casernes, vehicules, selectedIncident, selectedVehicle }: MapProps) {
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

    // --- Icons Setup ---
    const createIcon = (url: string) => new L.Icon({
        iconUrl: url,
        iconSize: [41, 41], // Adjusted to be square-ish
        iconAnchor: [20, 41],
        popupAnchor: [1, -34],
        shadowSize: [41, 41]
    });

    const fireStationIcon = createIcon('../src/assets/SP_caserne_03.png');

    // Incident Icons
    const incidentIcons: Record<number, L.Icon> = {
        1: createIcon('../src/assets/victime_02.png'),
        2: createIcon('../src/assets/incendie_vl_03.png'),
        3: createIcon('../src/assets/feu_01.png'),
        4: createIcon('../src/assets/SP_epi_ari-masque1.png'),
        5: createIcon('../src/assets/victime-noyade_01.png'),
        6: createIcon('../src/assets/repere-lumineux_orange.png'),
        7: createIcon('../src/assets/repere-lumineux_vert.png'),
        8: createIcon('../src/assets/operateur-cta.png'),
    };
    const defaultIncidentIcon = createIcon('../src/assets/feu_01.png');

    // Vehicle Icons
    const vehicleIcons: Record<number, L.Icon> = {
        1: createIcon('../src/assets/SP_vsav_03b.png'),
        2: createIcon('../src/assets/SP_vl-rouge_04.png'),
        3: createIcon('../src/assets/SP_fpt_03.png'),
        4: createIcon('../src/assets/SP_fnrbc_04.png'),
        5: createIcon('../src/assets/SP_vfitt_02.png'),
        6: createIcon('../src/assets/SP_vl-gris_04.png'),
        7: createIcon('../src/assets/SP_ccfm_03.png'),
    };
    const defaultVehicleIcon = createIcon('../src/assets/SP_mea_02.png');

    const getIncidentIcon = (typeId: number) => incidentIcons[typeId] || defaultIncidentIcon;
    const getVehicleIcon = (typeId?: number) => (typeId && vehicleIcons[typeId]) ? vehicleIcons[typeId] : defaultVehicleIcon;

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

                {selectedIncident && selectedIncident.latitude && selectedIncident.longitude && (
                    <MapController
                        center={[selectedIncident.latitude, selectedIncident.longitude]}
                        zoom={16}
                    />
                )}

                {selectedVehicle && selectedVehicle.latitude && selectedVehicle.longitude && (
                    <MapController
                        center={[selectedVehicle.latitude, selectedVehicle.longitude]}
                        zoom={16}
                    />
                )}

                <MarkerClusterGroup>
                    {incidents && incidents.map((incident) => (
                        incident.latitude && incident.longitude && incident.statut !== 'Terminé' ? (
                            <Marker
                                key={`inc-${incident.id_incident}`}
                                position={[incident.latitude, incident.longitude]}
                                icon={getIncidentIcon(incident.id_type_incident)}
                            >
                                <Popup>
                                    <div className="p-1">
                                        <span className="font-bold block text-sm text-red-600">{incident.statut}</span>
                                        <p className="text-xs m-0 font-bold">{incident.description}</p>
                                        <p className="text-xs text-gray-500">{incident.adresse_sinistre}</p>
                                    </div>
                                </Popup>
                            </Marker>
                        ) : null
                    ))}

                    {casernes && casernes.map((caserne) => (
                        caserne.latitude && caserne.longitude ? (
                            <Marker
                                key={`cas-${caserne.id_caserne}`}
                                position={[caserne.latitude, caserne.longitude]}
                                icon={fireStationIcon}
                            >
                                <Popup>
                                    <div className="p-1">
                                        <span className="font-bold block text-sm text-blue-600">Caserne</span>
                                        <p className="text-xs m-0 font-bold">{caserne.nom_caserne}</p>
                                    </div>
                                </Popup>
                            </Marker>
                        ) : null
                    ))}

                    {vehicules && vehicules.map((vehicule) => (
                        vehicule.latitude && vehicule.longitude ? (
                            <Marker
                                key={`veh-${vehicule.id_vehicule}`}
                                position={[vehicule.latitude, vehicule.longitude]}
                                icon={getVehicleIcon(vehicule.id_type_engin)}
                            >
                                <Popup>
                                    <div className="p-1">
                                        <span className="font-bold block text-sm text-green-600">Véhicule #{vehicule.id_vehicule}</span>
                                        <p className="text-xs m-0 font-bold">{vehicule.immatriculation}</p>
                                        <p className="text-xs text-gray-500">
                                            {vehicule.statut === 'Disponible' ? 'Disponible' : (vehicule.statut_intervention || vehicule.statut)}
                                        </p>
                                    </div>
                                </Popup>
                            </Marker>
                        ) : null
                    ))}
                </MarkerClusterGroup>
            </MapContainer>
        </div>
    );
}
