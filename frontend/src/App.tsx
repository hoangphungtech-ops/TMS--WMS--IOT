import React from 'react';
import { BrowserRouter, NavLink, Navigate, Route, Routes } from 'react-router-dom';
import { Activity, AlertTriangle, Box, LayoutDashboard, LogOut, MapPin, Radio, Thermometer, Truck, Warehouse } from 'lucide-react';
import { AuthProvider, useAuth } from './lib/auth';
import { LoginPage } from './pages/LoginPage';
import { DashboardPage } from './pages/DashboardPage';
import { WarehousesPage } from './pages/WarehousesPage';
import { InventoryPage } from './pages/InventoryPage';
import { FleetPage } from './pages/FleetPage';
import { TransportPage } from './pages/TransportPage';
import { TrackingPage } from './pages/TrackingPage';
import { IotPage } from './pages/IotPage';
import { TemperaturePage } from './pages/TemperaturePage';
import { AlertsPage } from './pages/AlertsPage';

const Shell: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user, logout } = useAuth();
  const nav = [
    { to: '/', label: 'Dashboard', icon: <LayoutDashboard size={16} />, roles: ['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_STAFF', 'DISPATCHER', 'IOT_VIEWER'] },
    { to: '/warehouses', label: 'Warehouses', icon: <Warehouse size={16} />, roles: ['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_STAFF', 'DISPATCHER', 'IOT_VIEWER'] },
    { to: '/inventory', label: 'Inventory', icon: <Box size={16} />, roles: ['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_STAFF', 'DISPATCHER', 'IOT_VIEWER'] },
    { to: '/transport', label: 'Transport', icon: <Truck size={16} />, roles: ['ADMIN', 'DISPATCHER', 'WAREHOUSE_MANAGER', 'DRIVER', 'IOT_VIEWER'] },
    { to: '/fleet', label: 'Fleet & Drivers', icon: <Activity size={16} />, roles: ['ADMIN', 'DISPATCHER', 'WAREHOUSE_MANAGER', 'DRIVER'] },
    { to: '/tracking', label: 'Live Tracking', icon: <MapPin size={16} />, roles: ['ADMIN', 'DISPATCHER', 'WAREHOUSE_MANAGER', 'IOT_VIEWER', 'DRIVER'] },
    { to: '/temperature', label: 'Temperature', icon: <Thermometer size={16} />, roles: ['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_STAFF', 'DISPATCHER', 'IOT_VIEWER'] },
    { to: '/iot', label: 'IoT & RFID', icon: <Radio size={16} />, roles: ['ADMIN', 'WAREHOUSE_MANAGER', 'IOT_VIEWER'] },
    { to: '/alerts', label: 'Alerts', icon: <AlertTriangle size={16} />, roles: ['ADMIN', 'WAREHOUSE_MANAGER', 'DISPATCHER', 'IOT_VIEWER'] },
  ];
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand"><Truck size={20} /> TMS-WMS-IoT</div>
        {nav.filter((n) => n.roles.some((role) => user?.roles.includes(role))).map((n) => (
          <NavLink key={n.to} to={n.to} end={n.to === '/'} className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}>
            {n.icon}<span>{n.label}</span>
          </NavLink>
        ))}
      </aside>
      <div className="main-area">
        <header className="topbar">
          <div style={{ fontSize: 13, color: '#8ea0bd' }}>
            Signed in as <strong style={{ color: '#e6edf7' }}>{user?.fullName}</strong> ({user?.roles.join(', ')})
          </div>
          <button className="btn btn-ghost btn-sm" onClick={logout}><LogOut size={14} /> Logout</button>
        </header>
        <main className="content">{children}</main>
      </div>
    </div>
  );
};

const Protected: React.FC<{ children: React.ReactNode; roles: string[] }> = ({ children, roles }) => {
  const { user, loading } = useAuth();
  if (loading) return <div style={{ padding: 40 }}>Loading...</div>;
  if (!user) return <Navigate to="/login" replace />;
  if (!roles.some((role) => user.roles.includes(role))) {
    return <div role="alert" style={{ padding: 40 }}>You do not have permission to access this page.</div>;
  }
  return <Shell>{children}</Shell>;
};

export const App: React.FC = () => (
  <AuthProvider>
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<Protected roles={['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_STAFF', 'DISPATCHER', 'IOT_VIEWER']}><DashboardPage /></Protected>} />
        <Route path="/warehouses" element={<Protected roles={['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_STAFF', 'DISPATCHER', 'IOT_VIEWER']}><WarehousesPage /></Protected>} />
        <Route path="/inventory" element={<Protected roles={['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_STAFF', 'DISPATCHER', 'IOT_VIEWER']}><InventoryPage /></Protected>} />
        <Route path="/transport" element={<Protected roles={['ADMIN', 'DISPATCHER', 'WAREHOUSE_MANAGER', 'DRIVER', 'IOT_VIEWER']}><TransportPage /></Protected>} />
        <Route path="/fleet" element={<Protected roles={['ADMIN', 'DISPATCHER', 'WAREHOUSE_MANAGER', 'DRIVER']}><FleetPage /></Protected>} />
        <Route path="/tracking" element={<Protected roles={['ADMIN', 'DISPATCHER', 'WAREHOUSE_MANAGER', 'IOT_VIEWER', 'DRIVER']}><TrackingPage /></Protected>} />
        <Route path="/temperature" element={<Protected roles={['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_STAFF', 'DISPATCHER', 'IOT_VIEWER']}><TemperaturePage /></Protected>} />
        <Route path="/iot" element={<Protected roles={['ADMIN', 'WAREHOUSE_MANAGER', 'IOT_VIEWER']}><IotPage /></Protected>} />
        <Route path="/alerts" element={<Protected roles={['ADMIN', 'WAREHOUSE_MANAGER', 'DISPATCHER', 'IOT_VIEWER']}><AlertsPage /></Protected>} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  </AuthProvider>
);
export default App;
