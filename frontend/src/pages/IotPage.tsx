import React, { useEffect, useState } from 'react';
import { apiRequest, PageResponse } from '../lib/api';

interface Device { id: number; deviceId: string; deviceType: string; name: string; siteCode: string; status: string; firmwareVersion: string | null; lastHeartbeatAt: string | null; }
interface RfidScan { id: number; deviceId: string; messageId: string; rfidTag: string; zoneCode: string; binCode: string; direction: string; rssi: number; processingStatus: string; eventTime: string; }

export const IotPage: React.FC = () => {
  const [devices, setDevices] = useState<Device[]>([]);
  const [scans, setScans] = useState<RfidScan[]>([]);
  const [err, setErr] = useState('');
  const [loading, setLoading] = useState(true);

  const load = () => {
    setLoading(true);
    setErr('');
    Promise.all([
      apiRequest<Device[]>('/api/v1/iot/devices'),
      apiRequest<PageResponse<RfidScan>>('/api/v1/iot/rfid-scans?size=30'),
    ])
      .then(([d, s]) => { setDevices(d); setScans(s.content); })
      .catch((e) => setErr(e.message))
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  return (
    <>
      <div className="page-header">
        <div>
          <h1 className="page-title">IoT Devices &amp; RFID Scans</h1>
          <div className="page-sub">ESP32 device registry, heartbeats &amp; idempotent RFID ingestion</div>
        </div>
        <button className="btn btn-ghost btn-sm" onClick={load} disabled={loading}>Refresh</button>
      </div>
      {err && <div className="error-banner">{err}</div>}
      {loading && <div role="status">Loading IoT devices and RFID scans...</div>}
      <div className="card table-wrap">
        <div style={{ fontWeight: 600, marginBottom: 10 }}>Registered Devices</div>
        <table>
          <thead><tr><th>Device ID</th><th>Type</th><th>Name</th><th>Site</th><th>Firmware</th><th>Status</th><th>Last Heartbeat</th></tr></thead>
          <tbody>
            {!loading && devices.map((d) => (
              <tr key={d.id}>
                <td><strong>{d.deviceId}</strong></td>
                <td>{d.deviceType}</td>
                <td>{d.name}</td>
                <td>{d.siteCode}</td>
                <td>{d.firmwareVersion || '-'}</td>
                <td><span className={`badge ${d.status === 'ONLINE' ? 'badge-green' : 'badge-gray'}`}>{d.status}</span></td>
                <td>{d.lastHeartbeatAt ? new Date(d.lastHeartbeatAt).toLocaleString() : '-'}</td>
              </tr>
            ))}
            {!loading && devices.length === 0 && <tr><td colSpan={7} style={{ color: '#8ea0bd' }}>No IoT devices registered.</td></tr>}
          </tbody>
        </table>
      </div>
      <div className="card table-wrap">
        <div style={{ fontWeight: 600, marginBottom: 10 }}>Recent RFID Scans</div>
        <table>
          <thead><tr><th>Tag</th><th>Device</th><th>Zone / Bin</th><th>Dir</th><th>RSSI</th><th>Status</th><th>Time</th></tr></thead>
          <tbody>
            {!loading && scans.map((s) => (
              <tr key={s.id}>
                <td><strong>{s.rfidTag}</strong></td>
                <td>{s.deviceId}</td>
                <td>{s.zoneCode || '-'} / {s.binCode || '-'}</td>
                <td>{s.direction}</td>
                <td>{s.rssi} dBm</td>
                <td><span className={`badge ${s.processingStatus === 'PROCESSED' ? 'badge-green' : s.processingStatus === 'UNMATCHED' ? 'badge-yellow' : 'badge-gray'}`}>{s.processingStatus}</span></td>
                <td>{new Date(s.eventTime).toLocaleString()}</td>
              </tr>
            ))}
            {!loading && scans.length === 0 && <tr><td colSpan={7} style={{ color: '#8ea0bd' }}>No RFID scans ingested yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
};
