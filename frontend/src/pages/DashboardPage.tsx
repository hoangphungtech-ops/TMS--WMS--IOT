import React, { useEffect, useState } from 'react';
import { apiRequest } from '../lib/api';

interface Summary {
  totalWarehouses: number;
  totalBins: number;
  totalProducts: number;
  totalQuantityOnHand: number;
  lowStockItems: number;
  openWarehouseOrders: number;
  totalVehicles: number;
  vehiclesInTransit: number;
  totalDrivers: number;
  activeShipments: number;
  deliveredShipments: number;
  activeTrips: number;
  totalDevices: number;
  onlineDevices: number;
  openAlerts: number;
}

export const DashboardPage: React.FC = () => {
  const [data, setData] = useState<Summary | null>(null);
  const [error, setError] = useState('');

  const load = () => {
    apiRequest<Summary>('/api/v1/reports/dashboard')
      .then(setData)
      .catch((e) => setError(e.message));
  };

  useEffect(() => {
    load();
    const id = setInterval(load, 15000);
    return () => clearInterval(id);
  }, []);

  return (
    <>
      <div className="page-header">
        <div>
          <h1 className="page-title">Operations Control Tower</h1>
          <div className="page-sub">Live snapshot across WMS, TMS, Fleet &amp; IoT</div>
        </div>
        <button className="btn btn-ghost btn-sm" onClick={load}>Refresh</button>
      </div>
      {error && <div className="error-banner">{error}</div>}
      {data && (
        <div className="kpi-grid">
          <div className="card">
            <div className="kpi-label">Warehouses / Bins</div>
            <div className="kpi-val">{data.totalWarehouses} / {data.totalBins}</div>
            <div className="kpi-meta">{data.openWarehouseOrders} open orders</div>
          </div>
          <div className="card">
            <div className="kpi-label">Total Stock On Hand</div>
            <div className="kpi-val">{Number(data.totalQuantityOnHand).toLocaleString()}</div>
            <div className="kpi-meta">{data.totalProducts} SKUs · {data.lowStockItems} low stock</div>
          </div>
          <div className="card">
            <div className="kpi-label">Fleet Status</div>
            <div className="kpi-val">{data.vehiclesInTransit} / {data.totalVehicles}</div>
            <div className="kpi-meta">in transit · {data.totalDrivers} drivers</div>
          </div>
          <div className="card">
            <div className="kpi-label">Shipments &amp; Trips</div>
            <div className="kpi-val">{data.activeShipments}</div>
            <div className="kpi-meta">{data.deliveredShipments} delivered · {data.activeTrips} active trips</div>
          </div>
          <div className="card">
            <div className="kpi-label">IoT Devices Online</div>
            <div className="kpi-val" style={{ color: '#34d399' }}>{data.onlineDevices} / {data.totalDevices}</div>
            <div className="kpi-meta">RFID &amp; GPS telemetry nodes</div>
          </div>
          <div className="card">
            <div className="kpi-label">Open Alerts</div>
            <div className="kpi-val" style={{ color: data.openAlerts > 0 ? '#f87171' : '#34d399' }}>{data.openAlerts}</div>
            <div className="kpi-meta">Unacknowledged exceptions</div>
          </div>
        </div>
      )}
    </>
  );
};
