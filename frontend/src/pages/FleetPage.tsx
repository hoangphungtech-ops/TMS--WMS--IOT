import React, { useEffect, useState } from 'react';
import { apiRequest } from '../lib/api';

interface Vehicle { id: number; plateNumber: string; vehicleType: string; brand: string; model: string; capacityKg: number; status: string; }
interface Driver { id: number; driverCode: string; fullName: string; phone: string; licenseNumber: string; licenseClass: string; status: string; }

export const FleetPage: React.FC = () => {
  const [vehicles, setVehicles] = useState<Vehicle[]>([]);
  const [drivers, setDrivers] = useState<Driver[]>([]);
  const [err, setErr] = useState('');

  useEffect(() => {
    Promise.all([
      apiRequest<Vehicle[]>('/api/v1/vehicles'),
      apiRequest<Driver[]>('/api/v1/drivers'),
    ]).then(([v, d]) => { setVehicles(v); setDrivers(d); }).catch((e) => setErr(e.message));
  }, []);

  const badge = (s: string) => s === 'AVAILABLE' ? 'badge-green' : s === 'IN_TRANSIT' ? 'badge-blue' : 'badge-yellow';

  return (
    <>
      <div className="page-header">
        <div>
          <h1 className="page-title">Fleet &amp; Drivers</h1>
          <div className="page-sub">Vehicle capacity, availability, and driver roster</div>
        </div>
      </div>
      {err && <div className="error-banner">{err}</div>}
      <div className="card table-wrap">
        <div style={{ fontWeight: 600, marginBottom: 10 }}>Vehicles</div>
        <table>
          <thead><tr><th>Plate</th><th>Type</th><th>Brand / Model</th><th>Capacity (kg)</th><th>Status</th></tr></thead>
          <tbody>
            {vehicles.map((v) => (
              <tr key={v.id}>
                <td><strong>{v.plateNumber}</strong></td>
                <td>{v.vehicleType}</td>
                <td>{v.brand} {v.model}</td>
                <td>{v.capacityKg}</td>
                <td><span className={`badge ${badge(v.status)}`}>{v.status}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="card table-wrap">
        <div style={{ fontWeight: 600, marginBottom: 10 }}>Drivers</div>
        <table>
          <thead><tr><th>Code</th><th>Full Name</th><th>Phone</th><th>License</th><th>Class</th><th>Status</th></tr></thead>
          <tbody>
            {drivers.map((d) => (
              <tr key={d.id}>
                <td><strong>{d.driverCode}</strong></td>
                <td>{d.fullName}</td>
                <td>{d.phone}</td>
                <td>{d.licenseNumber}</td>
                <td>{d.licenseClass}</td>
                <td><span className={`badge ${badge(d.status)}`}>{d.status}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
};
