import React, { useEffect, useState } from 'react';
import { apiRequest } from '../lib/api';
import { useAuth } from '../lib/auth';

interface Product { id: number; sku: string; name: string; rfidTag: string; unitOfMeasure: string; minStockThreshold: number; }
interface Balance {
  id: number; warehouseCode: string; binCode: string; sku: string; productName: string;
  lotNumber: string; quantityOnHand: number; availableQuantity: number; lowStock: boolean;
}
interface Warehouse { id: number; code: string; }
interface Bin { id: number; code: string; }

export const InventoryPage: React.FC = () => {
  const { hasRole } = useAuth();
  const canOperate = hasRole('ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_STAFF');
  const [products, setProducts] = useState<Product[]>([]);
  const [balances, setBalances] = useState<Balance[]>([]);
  const [warehouses, setWarehouses] = useState<Warehouse[]>([]);
  const [bins, setBins] = useState<Bin[]>([]);
  const [txType, setTxType] = useState<'receive' | 'dispatch'>('receive');
  const [form, setForm] = useState({ warehouseId: '', binId: '', productId: '', lotNumber: 'LOT-01', quantity: '10', notes: '' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async () => {
    const [p, b, w] = await Promise.all([
      apiRequest<Product[]>('/api/v1/products'),
      apiRequest<Balance[]>('/api/v1/inventory/balances'),
      apiRequest<Warehouse[]>('/api/v1/warehouses'),
    ]);
    setProducts(p);
    setBalances(b);
    setWarehouses(w);
    if (w.length > 0 && !form.warehouseId) {
      const whId = String(w[0].id);
      setForm((f) => ({ ...f, warehouseId: whId, productId: p[0] ? String(p[0].id) : '' }));
      const bList = await apiRequest<Bin[]>(`/api/v1/warehouses/${whId}/bins`);
      setBins(bList);
      if (bList.length > 0) setForm((f) => ({ ...f, binId: String(bList[0].id) }));
    }
  };

  useEffect(() => { load().catch((e) => setErr(e.message)); }, []);
  useEffect(() => {
    if (!form.warehouseId) return;
    apiRequest<Bin[]>(`/api/v1/warehouses/${form.warehouseId}/bins`)
      .then((bList) => {
        setBins(bList);
        setForm((f) => ({ ...f, binId: bList.some((b) => String(b.id) === f.binId) ? f.binId : (bList[0] ? String(bList[0].id) : '') }));
      })
      .catch((e) => setErr(e.message));
  }, [form.warehouseId]);

  const submitTx = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr(''); setMsg('');
    try {
      const payload = txType === 'receive'
        ? { warehouseId: Number(form.warehouseId), toBinId: Number(form.binId), productId: Number(form.productId), lotNumber: form.lotNumber, quantity: Number(form.quantity), notes: form.notes }
        : { warehouseId: Number(form.warehouseId), fromBinId: Number(form.binId), productId: Number(form.productId), lotNumber: form.lotNumber, quantity: Number(form.quantity), notes: form.notes };
      await apiRequest(`/api/v1/inventory/${txType}`, { method: 'POST', body: JSON.stringify(payload) });
      setMsg(`Inventory ${txType} recorded`);
      await load();
    } catch (e: any) { setErr(e.message); }
  };

  return (
    <>
      <div className="page-header">
        <div>
          <h1 className="page-title">Inventory &amp; Stock Balances</h1>
          <div className="page-sub">SKU catalog, real-time balances, atomic receive &amp; dispatch</div>
        </div>
      </div>
      {err && <div className="error-banner">{err}</div>}
      {msg && <div className="ok-banner">{msg}</div>}
      {canOperate && (
        <form className="card form-grid" onSubmit={submitTx}>
          <div className="field">
            <label>Operation</label>
            <select value={txType} onChange={(e) => setTxType(e.target.value as 'receive' | 'dispatch')}>
              <option value="receive">Receive (+)</option>
              <option value="dispatch">Dispatch (-)</option>
            </select>
          </div>
          <div className="field">
            <label>Warehouse</label>
            <select value={form.warehouseId} onChange={(e) => setForm({ ...form, warehouseId: e.target.value })}>
              {warehouses.map((w) => <option key={w.id} value={w.id}>{w.code}</option>)}
            </select>
          </div>
          <div className="field">
            <label>Bin</label>
            <select value={form.binId} onChange={(e) => setForm({ ...form, binId: e.target.value })}>
              {bins.map((b) => <option key={b.id} value={b.id}>{b.code}</option>)}
            </select>
          </div>
          <div className="field">
            <label>SKU</label>
            <select value={form.productId} onChange={(e) => setForm({ ...form, productId: e.target.value })}>
              {products.map((p) => <option key={p.id} value={p.id}>{p.sku} — {p.name}</option>)}
            </select>
          </div>
          <div className="field"><label>Lot</label><input value={form.lotNumber} onChange={(e) => setForm({ ...form, lotNumber: e.target.value })} /></div>
          <div className="field"><label>Quantity</label><input type="number" step="0.001" min="0.001" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} required /></div>
          <button className="btn" type="submit">Execute</button>
        </form>
      )}
      <div className="card table-wrap">
        <div style={{ fontWeight: 600, marginBottom: 10 }}>Stock Balances</div>
        <table>
          <thead><tr><th>Warehouse</th><th>Bin</th><th>SKU</th><th>Product</th><th>Lot</th><th>On Hand</th><th>Available</th><th>Status</th></tr></thead>
          <tbody>
            {balances.map((b) => (
              <tr key={b.id}>
                <td>{b.warehouseCode}</td>
                <td>{b.binCode}</td>
                <td><strong>{b.sku}</strong></td>
                <td>{b.productName}</td>
                <td>{b.lotNumber || '-'}</td>
                <td>{b.quantityOnHand}</td>
                <td>{b.availableQuantity}</td>
                <td><span className={`badge ${b.lowStock ? 'badge-red' : 'badge-green'}`}>{b.lowStock ? 'LOW STOCK' : 'OK'}</span></td>
              </tr>
            ))}
            {balances.length === 0 && <tr><td colSpan={8} style={{ color: '#8ea0bd' }}>No stock balances yet. Use Receive above to add stock.</td></tr>}
          </tbody>
        </table>
      </div>
      <div className="card table-wrap">
        <div style={{ fontWeight: 600, marginBottom: 10 }}>Products (SKUs)</div>
        <table>
          <thead><tr><th>SKU</th><th>Name</th><th>RFID Tag</th><th>UoM</th><th>Min Threshold</th></tr></thead>
          <tbody>
            {products.map((p) => (
              <tr key={p.id}><td><strong>{p.sku}</strong></td><td>{p.name}</td><td>{p.rfidTag || '-'}</td><td>{p.unitOfMeasure}</td><td>{p.minStockThreshold}</td></tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
};
