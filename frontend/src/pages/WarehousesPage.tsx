import React, { useEffect, useState } from 'react';
import { apiRequest } from '../lib/api';
import { useAuth } from '../lib/auth';

interface Warehouse { id: number; code: string; name: string; address: string; timezone: string; active: boolean; }
interface Bin { id: number; zoneCode: string; code: string; aisle: string; rack: string; level: string; binStatus: string; }

export const WarehousesPage: React.FC = () => {
  const { hasRole } = useAuth();
  const canEdit = hasRole('ADMIN', 'WAREHOUSE_MANAGER');
  const [warehouses, setWarehouses] = useState<Warehouse[]>([]);
  const [selectedWh, setSelectedWh] = useState<number | null>(null);
  const [bins, setBins] = useState<Bin[]>([]);
  const [form, setForm] = useState({ code: '', name: '', address: '' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async () => {
    const list = await apiRequest<Warehouse[]>('/api/v1/warehouses');
    setWarehouses(list);
    if (list.length > 0 && !selectedWh) {
      setSelectedWh(list[0].id);
    }
  };

  useEffect(() => { load().catch((e) => setErr(e.message)); }, []);
  useEffect(() => {
    if (selectedWh) apiRequest<Bin[]>(`/api/v1/warehouses/${selectedWh}/bins`).then(setBins).catch(() => {});
  }, [selectedWh]);

  const create = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr(''); setMsg('');
    try {
      await apiRequest('/api/v1/warehouses', { method: 'POST', body: JSON.stringify(form) });
      setForm({ code: '', name: '', address: '' });
      setMsg('Warehouse created');
      await load();
    } catch (e: any) { setErr(e.message); }
  };

  return (
    <>
      <div className="page-header">
        <div>
          <h1 className="page-title">Warehouses &amp; Locations</h1>
          <div className="page-sub">Sites, zones, and storage bins</div>
        </div>
      </div>
      {err && <div className="error-banner">{err}</div>}
      {msg && <div className="ok-banner">{msg}</div>}
      {canEdit && (
        <form className="card form-grid" onSubmit={create}>
          <div className="field"><label>Code</label><input value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} placeholder="WH-HN01" required /></div>
          <div className="field"><label>Name</label><input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Hanoi DC" required /></div>
          <div className="field"><label>Address</label><input value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} placeholder="Industrial Park" required /></div>
          <button className="btn" type="submit">Add Warehouse</button>
        </form>
      )}
      <div className="card table-wrap">
        <table>
          <thead><tr><th>Code</th><th>Name</th><th>Address</th><th>Timezone</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {warehouses.map((w) => (
              <tr key={w.id}>
                <td><strong>{w.code}</strong></td>
                <td>{w.name}</td>
                <td>{w.address}</td>
                <td>{w.timezone}</td>
                <td><span className={`badge ${w.active ? 'badge-green' : 'badge-gray'}`}>{w.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                <td><button className="btn btn-ghost btn-sm" onClick={() => setSelectedWh(w.id)}>View Bins</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="card table-wrap">
        <div style={{ fontWeight: 600, marginBottom: 10 }}>Bins for Warehouse #{selectedWh ?? '-'}</div>
        <table>
          <thead><tr><th>Zone</th><th>Bin Code</th><th>Aisle</th><th>Rack</th><th>Level</th><th>Status</th></tr></thead>
          <tbody>
            {bins.map((b) => (
              <tr key={b.id}>
                <td>{b.zoneCode}</td>
                <td><strong>{b.code}</strong></td>
                <td>{b.aisle || '-'}</td>
                <td>{b.rack || '-'}</td>
                <td>{b.level || '-'}</td>
                <td><span className="badge badge-blue">{b.binStatus}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
};
