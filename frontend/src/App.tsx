import React from 'react';
import { BrowserRouter, NavLink, Navigate, Route, Routes } from 'react-router-dom';
import { Activity, AlertTriangle, Box, LayoutDashboard, LogOut, MapPin, Radio, Truck, Warehouse } from 'lucide-react';
import { AuthProvider, useAuth } from './lib/auth';
import { LoginPage } from './pages/LoginPage';
import { DashboardPage } from './pages/DashboardPage';
import { WarehousesPage } from './pages/WarehousesPage';
import { InventoryPage } from './pages/InventoryPage';
import { FleetPage } from './pages/FleetPage';
import { TransportPage } from './pages/TransportPage';
import { TrackingPage } from './pages/TrackingPage';
import { IotPage } from './pages/IotPage';
import { AlertsPage } from './pages/AlertsPage';

const Shell: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user, logout } = useAuth();
  const nav = [
    { to: '/', label: 'Dashboard', icon: <LayoutDashboard size={16} /> },
    { to: '/warehouses', label: 'Warehouses', icon: <Warehouse size={16} /> },
    { to: '/inventory', label: 'Inventory', icon: <Box size={16} /> },
    { to: '/transport', label: 'Transport', icon: <Truck size={16} /> },
    { to: '/fleet', label: 'Fleet & Drivers', icon: <Activity size={16} /> },
    { to: '/tracking', label: 'Live Tracking', icon: <MapPin size={16} /> },
    { to: '/iot', label: 'IoT & RFID', icon: <Radio size={16} /> },
    { to: '/alerts', label: 'Alerts', icon: <AlertTriangle size={16} /> },
  ];
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand"><Truck size={20} /> TMS-WMS-IoT</div>
        {nav.map((n) => (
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

const Protected: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user, loading } = useAuth();
  if (loading) return <div style={{ padding: 40 }}>Loading...</div>;
  if (!user) return <Navigate to="/login" replace />;
  return <Shell>{children}</Shell>;
};

export const App: React.FC = () => (
  <AuthProvider>
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<Protected><DashboardPage /></Protected>} />
        <Route path="/warehouses" element={<Protected><WarehousesPage /></Protected>} />
        <Route path="/inventory" element={<Protected><InventoryPage /></Protected>} />
        <Route path="/transport" element={<Protected><TransportPage /></Protected>} />
        <Route path="/fleet" element={<Protected><FleetPage /></Protected>} />
        <Route path="/tracking" element={<Protected><TrackingPage /></Protected>} />
        <Route path="/iot" element={<Protected><IotPage /></Protected>} />
        <Route path="/alerts" element={<Protected><AlertsPage /></Protected>} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  </AuthProvider>
);
export default App;
