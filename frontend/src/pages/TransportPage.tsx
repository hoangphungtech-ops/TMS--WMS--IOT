import React, { useEffect, useState } from 'react';
import { apiRequest, PageResponse } from '../lib/api';
import { useAuth } from '../lib/auth';

interface Shipment { id: number; shipmentCode: string; originAddress: string; destinationName: string; destinationAddress: string; priority: string; status: string; cargoWeightKg: number; }
interface Trip { id: number; tripCode: string; vehiclePlate: string | null; driverName: string | null; status: string; totalDistanceKm: number | null; }

export const TransportPage: React.FC = () => {
  const { hasRole } = useAuth();
  const canPlan = hasRole('ADMIN', 'DISPATCHER');
  const [shipments, setShipments] = useState<Shipment[]>([]);
  const [trips, setTrips] = useState<Trip[]>([]);
  const [form, setForm] = useState({ originAddress: 'Tan Binh Industrial Park, HCMC', destinationName: '', destinationAddress: '', cargoWeightKg: '100' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async () => {
    const [s, t] = await Promise.all([
      apiRequest<PageResponse<Shipment>>('/api/v1/shipments?size=50'),
      apiRequest<PageResponse<Trip>>('/api/v1/trips?size=50'),
    ]);
    setShipments(s.content);
    setTrips(t.content);
  };

  useEffect(() => { load().catch((e) => setErr(e.message)); }, []);

  const createShipment = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr(''); setMsg('');
    try {
      await apiRequest('/api/v1/shipments', {
        method: 'POST',
        body: JSON.stringify({ ...form, cargoWeightKg: Number(form.cargoWeightKg) }),
      });
      setForm({ ...form, destinationName: '', destinationAddress: '' });
      setMsg('Shipment created');
      await load();
    } catch (e: any) { setErr(e.message); }
  };

  return (
    <>
      <div className="page-header">
        <div>
          <h1 className="page-title">Transport &amp; Trips</h1>
          <div className="page-sub">Shipments, trip planning, vehicle dispatch &amp; POD</div>
        </div>
      </div>
      {err && <div className="error-banner">{err}</div>}
      {msg && <div className="ok-banner">{msg}</div>}
      {canPlan && (
        <form className="card form-grid" onSubmit={createShipment}>
          <div className="field"><label>Destination Name</label><input value={form.destinationName} onChange={(e) => setForm({ ...form, destinationName: e.target.value })} placeholder="Customer ABC" required /></div>
          <div className="field"><label>Destination Address</label><input value={form.destinationAddress} onChange={(e) => setForm({ ...form, destinationAddress: e.target.value })} placeholder="District 1, HCMC" required /></div>
          <div className="field"><label>Weight (kg)</label><input type="number" min="0" value={form.cargoWeightKg} onChange={(e) => setForm({ ...form, cargoWeightKg: e.target.value })} /></div>
          <button className="btn" type="submit">Create Shipment</button>
        </form>
      )}
      <div className="card table-wrap">
        <div style={{ fontWeight: 600, marginBottom: 10 }}>Shipments</div>
        <table>
          <thead><tr><th>Code</th><th>Destination</th><th>Address</th><th>Weight (kg)</th><th>Priority</th><th>Status</th></tr></thead>
          <tbody>
            {shipments.map((s) => (
              <tr key={s.id}>
                <td><strong>{s.shipmentCode}</strong></td>
                <td>{s.destinationName}</td>
                <td>{s.destinationAddress}</td>
                <td>{s.cargoWeightKg}</td>
                <td><span className="badge badge-yellow">{s.priority}</span></td>
                <td><span className={`badge ${s.status === 'DELIVERED' ? 'badge-green' : 'badge-blue'}`}>{s.status}</span></td>
              </tr>
            ))}
            {shipments.length === 0 && <tr><td colSpan={6} style={{ color: '#8ea0bd' }}>No shipments yet.</td></tr>}
          </tbody>
        </table>
      </div>
      <div className="card table-wrap">
        <div style={{ fontWeight: 600, marginBottom: 10 }}>Trips</div>
        <table>
          <thead><tr><th>Trip Code</th><th>Vehicle</th><th>Driver</th><th>Distance (km)</th><th>Status</th></tr></thead>
          <tbody>
            {trips.map((t) => (
              <tr key={t.id}>
                <td><strong>{t.tripCode}</strong></td>
                <td>{t.vehiclePlate || 'Unassigned'}</td>
                <td>{t.driverName || 'Unassigned'}</td>
                <td>{t.totalDistanceKm ?? '-'}</td>
                <td><span className="badge badge-blue">{t.status}</span></td>
              </tr>
            ))}
            {trips.length === 0 && <tr><td colSpan={5} style={{ color: '#8ea0bd' }}>No trips yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
};
