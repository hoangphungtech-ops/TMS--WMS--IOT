import React, { useEffect, useRef, useState } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { apiRequest } from '../lib/api';

interface TelemetryPoint {
  id: number;
  deviceId: string;
  vehiclePlate: string | null;
  tripCode: string | null;
  latitude: number;
  longitude: number;
  speedKmh: number;
  batteryPct: number | null;
  recordedAt: string;
}

export const TrackingPage: React.FC = () => {
  const mapEl = useRef<HTMLDivElement>(null);
  const mapRef = useRef<L.Map | null>(null);
  const markersRef = useRef<L.LayerGroup | null>(null);
  const [points, setPoints] = useState<TelemetryPoint[]>([]);
  const [err, setErr] = useState('');

  const load = async () => {
    try {
      const data = await apiRequest<TelemetryPoint[]>('/api/v1/tracking/vehicles/latest');
      setPoints(data);
    } catch (e: any) {
      setErr(e.message);
    }
  };

  useEffect(() => {
    if (mapEl.current && !mapRef.current) {
      mapRef.current = L.map(mapEl.current).setView([10.795, 106.665], 12);
      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '&copy; OpenStreetMap contributors',
      }).addTo(mapRef.current);
      markersRef.current = L.layerGroup().addTo(mapRef.current);
    }
    load();
    const id = setInterval(load, 8000);
    return () => {
      clearInterval(id);
    };
  }, []);

  useEffect(() => {
    if (!markersRef.current) return;
    markersRef.current.clearLayers();
    points.forEach((p) => {
      L.circleMarker([Number(p.latitude), Number(p.longitude)], {
        radius: 9,
        color: Number(p.speedKmh) > 80 ? '#ef4444' : '#38bdf8',
        fillColor: Number(p.speedKmh) > 80 ? '#ef4444' : '#10b981',
        fillOpacity: 0.85,
      })
        .bindPopup(`<strong>${p.vehiclePlate || p.deviceId}</strong><br/>Speed: ${p.speedKmh} km/h<br/>Battery: ${p.batteryPct ?? '-'}%`)
        .addTo(markersRef.current!);
    });
    if (points.length > 0 && mapRef.current) {
      mapRef.current.setView([Number(points[0].latitude), Number(points[0].longitude)], 12);
    }
  }, [points]);

  return (
    <>
      <div className="page-header">
        <div>
          <h1 className="page-title">Live GPS Tracking</h1>
          <div className="page-sub">Latest vehicle telemetry refreshed every 8s</div>
        </div>
        <button className="btn btn-ghost btn-sm" onClick={load}>Refresh</button>
      </div>
      {err && <div className="error-banner">{err}</div>}
      <div className="card" style={{ padding: 8 }}>
        <div ref={mapEl} className="map-box" />
      </div>
      <div className="card table-wrap">
        <table>
          <thead><tr><th>Vehicle</th><th>Device</th><th>Lat</th><th>Lng</th><th>Speed (km/h)</th><th>Battery</th><th>Recorded At</th></tr></thead>
          <tbody>
            {points.map((p) => (
              <tr key={p.id}>
                <td><strong>{p.vehiclePlate || '-'}</strong></td>
                <td>{p.deviceId}</td>
                <td>{p.latitude}</td>
                <td>{p.longitude}</td>
                <td><span className={`badge ${Number(p.speedKmh) > 80 ? 'badge-red' : 'badge-green'}`}>{p.speedKmh}</span></td>
                <td>{p.batteryPct ?? '-'}%</td>
                <td>{new Date(p.recordedAt).toLocaleString()}</td>
              </tr>
            ))}
            {points.length === 0 && <tr><td colSpan={7} style={{ color: '#8ea0bd' }}>No GPS telemetry yet. Run iot_simulator.py to populate live positions.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
};
