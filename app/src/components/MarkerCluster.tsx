import { createPathComponent } from '@react-leaflet/core';
import L from 'leaflet';
import 'leaflet.markercluster';
import 'leaflet.markercluster/dist/MarkerCluster.Default.css';
import 'leaflet.markercluster/dist/MarkerCluster.css';

// Create the component using react-leaflet's core API
const MarkerClusterGroup = createPathComponent(({ children: _c, ...props }, ctx) => {
    const instance = new L.MarkerClusterGroup(props);

    return {
        instance,
        context: { ...ctx, layerContainer: instance },
    };
});

export default MarkerClusterGroup;
