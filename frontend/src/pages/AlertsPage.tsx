import React, { useEffect, useState } from 'react';
import { apiRequest, PageResponse } from '../lib/api';
import { useAuth } from '../lib/auth';

interface AlertItem {
  id: number; alertCode: string; deviceId: string | null; alertType: string;
  severity: string; title: string; message: string; acknowledged: boolean;
  resolvedAt: string | null; createdAt: string;
}

export const AlertsPage: React.FC = () => {
  const { hasRole } = useAuth();
  const canAct = hasRole('ADMIN', 'WAREHOUSE_MANAGER', 'DISPATCHER');
  const [alerts, setAlerts] = useState<AlertItem[]>([]);
  const [err, setErr] = useState('');

  const load = () => {
    apiRequest<PageResponse<AlertItem>>('/api/v1/alerts?size=50')
      .then((res) => setAlerts(res.content))
      .catch((e) => setErr(e.message));
  };

  useEffect(() => { load(); }, []);

  const act = async (id: number, action: 'acknowledge' | 'resolve') => {
    try {
      await apiRequest(`/api/v1/alerts/${id}/${action}`, { method: 'POST' });
      load();
    } catch (e: any) { setErr(e.message); }
  };

  return (
    <>
      <div className="page-header">
        <div>
          <h1 className="page-title">Alerts &amp; Exceptions</h1>
          <div className="page-sub">Overspeed, unmatched RFID, offline LWT &amp; stock exceptions</div>
        </div>
        <button className="btn btn-ghost btn-sm" onClick={load}>Refresh</button>
      </div>
      {err && <div className="error-banner">{err}</div>}
      <div className="card table-wrap">
        <table>
          <thead><tr><th>Code</th><th>Severity</th><th>Type</th><th>Title</th><th>Device</th><th>State</th><th>Time</th><th></th></tr></thead>
          <tbody>
            {alerts.map((a) => (
              <tr key={a.id}>
                <td><strong>{a.alertCode}</strong></td>
                <td><span className={`badge ${a.severity === 'CRITICAL' ? 'badge-red' : 'badge-yellow'}`}>{a.severity}</span></td>
                <td>{a.alertType}</td>
                <td>{a.title}</td>
                <td>{a.deviceId || '-'}</td>
                <td><span className={`badge ${a.resolvedAt ? 'badge-green' : a.acknowledged ? 'badge-blue' : 'badge-red'}`}>{a.resolvedAt ? 'RESOLVED' : a.acknowledged ? 'ACK' : 'OPEN'}</span></td>
                <td>{new Date(a.createdAt).toLocaleString()}</td>
                <td style={{ display: 'flex', gap: 6 }}>
                  {canAct && !a.acknowledged && <button className="btn btn-ghost btn-sm" onClick={() => act(a.id, 'acknowledge')}>Ack</button>}
                  {canAct && !a.resolvedAt && <button className="btn btn-sm" onClick={() => act(a.id, 'resolve')}>Resolve</button>}
                </td>
              </tr>
            ))}
            {alerts.length === 0 && <tr><td colSpan={8} style={{ color: '#8ea0bd' }}>No alerts recorded.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
};
