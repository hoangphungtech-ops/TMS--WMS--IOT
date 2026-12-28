import React, { useEffect, useState } from 'react';
import { apiRequest, PageResponse } from '../lib/api';
import { connectStomp, WsStatus } from '../lib/stomp';

interface TempReading {
  id: number;
  deviceId: string;
  messageId: string;
  warehouseId: number | null;
  vehicleId: number | null;
  zoneCode: string | null;
  temperatureC: number;
  humidityPct: number | null;
  sensorType: string;
  thresholdMinC: number | null;
  thresholdMaxC: number | null;
  outOfRange: boolean;
  recordedAt: string;
  receivedAt: string;
}

interface Thresholds {
  minC: number;
  maxC: number;
  alertCooldownSeconds: number;
}

interface Device {
  id: number;
  deviceId: string;
  deviceType: string;
  name: string;
  status: string;
  lastHeartbeatAt: string | null;
}

interface AlertItem {
  id: number;
  alertCode: string;
  deviceId: string | null;
  alertType: string;
  severity: string;
  title: string;
  message: string;
  acknowledged: boolean;
  resolvedAt: string | null;
  createdAt: string;
}

export const TemperaturePage: React.FC = () => {
  const [latest, setLatest] = useState<TempReading[]>([]);
  const [history, setHistory] = useState<TempReading[]>([]);
  const [thresholds, setThresholds] = useState<Thresholds | null>(null);
  const [devices, setDevices] = useState<Device[]>([]);
  const [alerts, setAlerts] = useState<AlertItem[]>([]);
  const [deviceFilter, setDeviceFilter] = useState('');
  const [wsStatus, setWsStatus] = useState<WsStatus>('connecting');
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState('');

  const load = async (selectedDevice = deviceFilter) => {
    setErr('');
    try {
      const qs = selectedDevice ? `&deviceId=${encodeURIComponent(selectedDevice)}` : '';
      const [lat, hist, th, dev, alt] = await Promise.all([
        apiRequest<TempReading[]>('/api/v1/iot/temperature/latest'),
        apiRequest<PageResponse<TempReading>>(`/api/v1/iot/temperature?size=40${qs}`),
        apiRequest<Thresholds>('/api/v1/iot/temperature/thresholds'),
        apiRequest<Device[]>('/api/v1/iot/devices'),
        apiRequest<PageResponse<AlertItem>>('/api/v1/alerts?size=30'),
      ]);
      setLatest(lat);
      setHistory(hist.content);
      setThresholds(th);
      setDevices(dev.filter((d) => d.deviceType === 'ESP32_TEMPERATURE' || d.deviceType === 'SENSOR_GATEWAY'));
      setAlerts(alt.content.filter((a) => a.alertType === 'TEMPERATURE_OUT_OF_RANGE'));
    } catch (e: any) {
      setErr(e.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load(deviceFilter);
  }, [deviceFilter]);

  useEffect(() => {
    const disconnect = connectStomp(
      [
        {
          destination: '/topic/iot/temperature',
          onMessage: (reading: TempReading) => {
            setLatest((prev) => {
              const filtered = prev.filter((item) => item.deviceId !== reading.deviceId);
              return [...filtered, reading].sort((a, b) => a.deviceId.localeCompare(b.deviceId));
            });
            setHistory((prev) => {
              if (deviceFilter && reading.deviceId !== deviceFilter) return prev;
              const next = [reading, ...prev.filter((r) => r.id !== reading.id)];
              return next.slice(0, 40);
            });
            setDevices((prev) =>
              prev.map((d) =>
                d.deviceId === reading.deviceId
                  ? { ...d, status: 'ONLINE', lastHeartbeatAt: reading.receivedAt }
                  : d,
              ),
            );
          },
        },
        {
          destination: '/topic/alerts',
          onMessage: (alert: AlertItem) => {
            if (alert.alertType !== 'TEMPERATURE_OUT_OF_RANGE') return;
            setAlerts((prev) => [alert, ...prev.filter((a) => a.id !== alert.id)].slice(0, 20));
          },
        },
      ],
      setWsStatus,
    );
    return disconnect;
  }, [deviceFilter]);

  const deviceStatusMap = new Map(devices.map((d) => [d.deviceId, d]));
  const wsBadgeClass =
    wsStatus === 'connected' ? 'badge-green' : wsStatus === 'reconnecting' ? 'badge-yellow' : 'badge-gray';

  return (
    <>
      <div className="page-header">
        <div>
          <h1 className="page-title">Temperature Monitoring (DS18B20)</h1>
          <div className="page-sub">
            {thresholds
              ? `Allowed range: ${thresholds.minC}°C – ${thresholds.maxC}°C · Alert cooldown: ${thresholds.alertCooldownSeconds}s`
              : 'Live cold-chain telemetry via MQTT & WebSocket'}
          </div>
        </div>
        <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
          <span className={`badge ${wsBadgeClass}`}>WS: {wsStatus.toUpperCase()}</span>
          <button className="btn btn-ghost btn-sm" onClick={() => load(deviceFilter)}>Refresh</button>
        </div>
      </div>

      {err && <div className="error-banner">{err}</div>}
      {loading && <div role="status">Loading temperature telemetry...</div>}

      <div className="kpi-grid">
        {latest.map((item) => {
          const dev = deviceStatusMap.get(item.deviceId);
          return (
            <div className="card" key={item.deviceId} style={{ borderColor: item.outOfRange ? '#ef4444' : undefined }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span className="kpi-label">{item.deviceId}</span>
                <span className={`badge ${dev?.status === 'ONLINE' ? 'badge-green' : 'badge-gray'}`}>
                  {dev?.status || 'UNKNOWN'}
                </span>
              </div>
              <div className="kpi-val" style={{ color: item.outOfRange ? '#f87171' : '#34d399' }}>
                {Number(item.temperatureC).toFixed(2)} °C
              </div>
              <div className="kpi-meta">
                {item.outOfRange ? 'OUT OF RANGE' : 'IN RANGE'} · {item.zoneCode || item.sensorType} ·{' '}
                {new Date(item.recordedAt).toLocaleTimeString()}
              </div>
            </div>
          );
        })}
        {!loading && latest.length === 0 && (
          <div className="card" style={{ color: '#8ea0bd' }}>
            No temperature readings yet. Publish via ESP32 DS18B20 or simulator.
          </div>
        )}
      </div>

      <div className="card table-wrap">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
          <div style={{ fontWeight: 600 }}>Temperature History</div>
          <select value={deviceFilter} onChange={(e) => setDeviceFilter(e.target.value)}>
            <option value="">All Devices</option>
            {Array.from(new Set([...devices.map((d) => d.deviceId), ...latest.map((l) => l.deviceId)])).map((id) => (
              <option key={id} value={id}>{id}</option>
            ))}
          </select>
        </div>
        <table>
          <thead>
            <tr>
              <th>Device</th><th>Zone</th><th>Temp (°C)</th><th>Humidity</th>
              <th>Threshold</th><th>State</th><th>Recorded At (UTC/Local)</th>
            </tr>
          </thead>
          <tbody>
            {history.map((r) => (
              <tr key={r.id}>
                <td><strong>{r.deviceId}</strong></td>
                <td>{r.zoneCode || '-'}</td>
                <td style={{ color: r.outOfRange ? '#f87171' : undefined, fontWeight: 600 }}>
                  {Number(r.temperatureC).toFixed(2)}
                </td>
                <td>{r.humidityPct !== null ? `${r.humidityPct}%` : '-'}</td>
                <td>{r.thresholdMinC ?? '-'} to {r.thresholdMaxC ?? '-'} °C</td>
                <td>
                  <span className={`badge ${r.outOfRange ? 'badge-red' : 'badge-green'}`}>
                    {r.outOfRange ? 'OUT_OF_RANGE' : 'NORMAL'}
                  </span>
                </td>
                <td>{new Date(r.recordedAt).toLocaleString()}</td>
              </tr>
            ))}
            {!loading && history.length === 0 && (
              <tr><td colSpan={7} style={{ color: '#8ea0bd' }}>No temperature history matching filter.</td></tr>
            )}
          </tbody>
        </table>
      </div>

      <div className="card table-wrap">
        <div style={{ fontWeight: 600, marginBottom: 10 }}>Recent Temperature Alerts</div>
        <table>
          <thead><tr><th>Code</th><th>Device</th><th>Severity</th><th>Message</th><th>State</th><th>Time</th></tr></thead>
          <tbody>
            {alerts.map((a) => (
              <tr key={a.id}>
                <td><strong>{a.alertCode}</strong></td>
                <td>{a.deviceId || '-'}</td>
                <td><span className="badge badge-red">{a.severity}</span></td>
                <td>{a.message}</td>
                <td><span className={`badge ${a.resolvedAt ? 'badge-green' : a.acknowledged ? 'badge-blue' : 'badge-red'}`}>{a.resolvedAt ? 'RESOLVED' : a.acknowledged ? 'ACK' : 'OPEN'}</span></td>
                <td>{new Date(a.createdAt).toLocaleString()}</td>
              </tr>
            ))}
            {!loading && alerts.length === 0 && (
              <tr><td colSpan={6} style={{ color: '#8ea0bd' }}>No temperature alerts recorded.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </>
  );
};
