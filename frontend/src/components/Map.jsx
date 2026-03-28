import { useEffect, useRef, useState } from 'react';
import { createMap } from 'maplibre-gl-js-amplify';
import maplibregl from 'maplibre-gl';
import 'maplibre-gl/dist/maplibre-gl.css';
import '../styles/Map.css';

// Custom SVG markers
function createMarkerElement(color) {
  const el = document.createElement('div');
  el.className = 'custom-marker';
  el.innerHTML = `
    <svg viewBox="0 0 24 24" width="32" height="32" stroke="#fff" stroke-width="1.5" fill="${color}">
      <path d="M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5c-1.38 0-2.5-1.12-2.5-2.5s1.12-2.5 2.5-2.5 2.5 1.12 2.5 2.5-1.12 2.5-2.5 2.5z" />
    </svg>
  `;
  return el;
}

export function Map({ pickupLocation, dropoffLocation, routeGeometry, driverLocation, driverName }) {
  const mapContainer = useRef(null);
  const mapRef = useRef(null);
  
  // Marker Refs to update positions without re-rendering map
  const pickupMarkerRef = useRef(null);
  const dropoffMarkerRef = useRef(null);
  const driverMarkerRef = useRef(null);

  const [mapError, setMapError] = useState(null);

  useEffect(() => {
    let _map;

    const initializeMap = async () => {
      try {
        _map = await createMap({
          container: mapContainer.current,
          center: [-74.0060, 40.7128], // Initial center (NY)
          zoom: 13,
          hash: false,
        });

        // Add standard MapLibre navigation controls
        _map.addControl(new maplibregl.NavigationControl(), 'top-right');
        mapRef.current = _map;

      } catch (err) {
        console.error('Error creating AWS map:', err);
        setMapError('Ensure AWS Identity Pool & Map Resource are configured in aws-exports.js');
      }
    };

    if (!mapRef.current && mapContainer.current) {
      initializeMap();
    }

    return () => {
      if (_map) _map.remove();
      mapRef.current = null;
    };
  }, []);

  // Handle marker updates & bounds
  useEffect(() => {
    if (!mapRef.current) return;
    const map = mapRef.current;

    const bounds = new maplibregl.LngLatBounds();
    let hasPoints = false;

    // --- Pickup Marker ---
    if (pickupLocation?.lat && pickupLocation?.lon) {
      const lngLat = [Number(pickupLocation.lon), Number(pickupLocation.lat)];
      if (!pickupMarkerRef.current) {
        pickupMarkerRef.current = new maplibregl.Marker({ element: createMarkerElement('#10b981') })
          .setLngLat(lngLat)
          .addTo(map);
      } else {
        pickupMarkerRef.current.setLngLat(lngLat);
      }
      bounds.extend(lngLat);
      hasPoints = true;
    } else if (pickupMarkerRef.current) {
      pickupMarkerRef.current.remove();
      pickupMarkerRef.current = null;
    }

    // --- Dropoff Marker ---
    if (dropoffLocation?.lat && dropoffLocation?.lon) {
      const lngLat = [Number(dropoffLocation.lon), Number(dropoffLocation.lat)];
      if (!dropoffMarkerRef.current) {
        dropoffMarkerRef.current = new maplibregl.Marker({ element: createMarkerElement('#f97316') })
          .setLngLat(lngLat)
          .addTo(map);
      } else {
        dropoffMarkerRef.current.setLngLat(lngLat);
      }
      bounds.extend(lngLat);
      hasPoints = true;
    } else if (dropoffMarkerRef.current) {
      dropoffMarkerRef.current.remove();
      dropoffMarkerRef.current = null;
    }

    // --- Driver Marker ---
    if (driverLocation?.lat && driverLocation?.lon) {
      const lngLat = [Number(driverLocation.lon), Number(driverLocation.lat)];
      if (!driverMarkerRef.current) {
        // Add optional popup for driver name
        const popup = new maplibregl.Popup({ offset: 25 }).setText(driverName || 'Driver');
        driverMarkerRef.current = new maplibregl.Marker({ element: createMarkerElement('#3b82f6') })
          .setLngLat(lngLat)
          .setPopup(popup)
          .addTo(map);
      } else {
        driverMarkerRef.current.setLngLat(lngLat);
      }
      bounds.extend(lngLat);
      hasPoints = true;
    } else if (driverMarkerRef.current) {
      driverMarkerRef.current.remove();
      driverMarkerRef.current = null;
    }

    // Auto-fit bounds if we have points
    if (hasPoints) {
      map.fitBounds(bounds, {
        padding: 50,
        maxZoom: 15,
        duration: 800 // smooth transition
      });
    }

  }, [pickupLocation, dropoffLocation, driverLocation, driverName]);

  // Handle route line drawing
  useEffect(() => {
    if (!mapRef.current) return;
    const map = mapRef.current;

    // Remove old route if routeGeometry is null
    if (!routeGeometry) {
      if (map.getLayer('route-line-casing')) map.removeLayer('route-line-casing');
      if (map.getLayer('route-line')) map.removeLayer('route-line');
      if (map.getSource('route')) map.removeSource('route');
      return;
    }

    // AWS Location returns { LineString: [[lon, lat], [lon, lat]] }
    const lineString = routeGeometry.LineString || routeGeometry;

    const geojsonObj = {
      type: 'Feature',
      properties: {},
      geometry: {
        type: 'LineString',
        coordinates: lineString
      }
    };

    if (!map.getSource('route')) {
      map.addSource('route', {
        type: 'geojson',
        data: geojsonObj
      });

      // Background casing line
      map.addLayer({
        id: 'route-line-casing',
        type: 'line',
        source: 'route',
        layout: {
          'line-join': 'round',
          'line-cap': 'round'
        },
        paint: {
          'line-color': '#064e3b', // darker green casing
          'line-width': 10,
          'line-opacity': 0.6
        }
      });

      // Main route line
      map.addLayer({
        id: 'route-line',
        type: 'line',
        source: 'route',
        layout: {
          'line-join': 'round',
          'line-cap': 'round'
        },
        paint: {
          'line-color': '#34d399', // super bright emerald
          'line-width': 5,
          'line-opacity': 1.0
        }
      });
    } else {
      map.getSource('route').setData(geojsonObj);
    }
  }, [routeGeometry]);

  if (mapError) {
    return (
      <div className="map-error">
        <p>⚠️ AWS Location Service Error</p>
        <small>{mapError}</small>
      </div>
    );
  }

  return (
    <div className="map-container">
      <div ref={mapContainer} className="maplibre-map-layer" />
    </div>
  );
}
