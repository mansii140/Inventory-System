// ============================================================
// script.js — Inventory Management System
// Java backend se data fetch karta hai
// ============================================================

const API = 'http://localhost:8080/api';
let currentPage = 'dashboard';
let allProducts = [];

// ─── PAGE NAVIGATION ──────────────────────────────────────────────────────────

function showPage(page) {
  document.querySelectorAll('.page').forEach(p => p.classList.remove('active'));
  document.querySelectorAll('.nav-item').forEach(n => n.classList.remove('active'));
  document.getElementById('page-' + page).classList.add('active');

  const navMap = {
    dashboard: 'dashboard', products: 'products',
    sales: 'sales', history: 'history'
  };
  document.querySelectorAll('.nav-item').forEach(n => {
    if (n.dataset.page === page) n.classList.add('active');
  });

  const titles = {
    dashboard: 'Dashboard',
    products:  'Products & Stock',
    sales:     'Make a Sale',
    history:   'Sales History'
  };
  document.getElementById('page-title').textContent = titles[page] || page;
  currentPage = page;

  const btn = document.getElementById('topbar-btn');
  if (page === 'products') { btn.textContent = '+ Add Product'; btn.style.display = ''; }
  else btn.style.display = 'none';

  loadPage(page);
}

function handleTopbarBtn() {
  if (currentPage === 'products') openModal('modal-add-product');
}

// ─── DATA LOADING ──────────────────────────────────────────────────────────────

async function loadPage(page) {
  if      (page === 'dashboard') await loadDashboard();
  else if (page === 'products')  await loadProducts();
  else if (page === 'sales')     await loadSalesPage();
  else if (page === 'history')   await loadHistory();
}

// Dashboard — stats + low stock alert
async function loadDashboard() {
  try {
    const [stats, lowStock] = await Promise.all([
      fetch(`${API}/stats`).then(r => r.json()),
      fetch(`${API}/products/lowstock`).then(r => r.json())
    ]);

    document.getElementById('stat-products').textContent  = stats.totalProducts;
    document.getElementById('stat-stock').textContent     = stats.totalStock;
    document.getElementById('stat-sales').textContent     = stats.totalSales;
    document.getElementById('stat-revenue').textContent   = '₹' + formatNum(stats.totalRevenue);
    document.getElementById('stat-lowstock').textContent  = stats.lowStock;
    document.getElementById('stat-top').textContent       = stats.topProduct || '—';

    // Low stock alert
    const alertBox = document.getElementById('low-stock-alert');
    if (lowStock.length > 0) {
      alertBox.style.display = 'flex';
      alertBox.innerHTML = `⚠️ <strong>${lowStock.length} products</strong> have low stock: 
        ${lowStock.slice(0,3).map(p => p.name).join(', ')}${lowStock.length > 3 ? '...' : ''}`;
    } else {
      alertBox.style.display = 'none';
    }

    // Recent sales
    const sales = await fetch(`${API}/sales`).then(r => r.json());
    const recent = [...sales].reverse().slice(0, 6);
    const tbody = document.getElementById('recent-sales-tbody');
    tbody.innerHTML = recent.length === 0 ? emptyRow('No sales yet', 4) :
      recent.map(s => `<tr>
        <td><strong>${s.productName}</strong></td>
        <td>${s.quantity}</td>
        <td style="color:var(--green)">₹${formatNum(s.totalPrice)}</td>
        <td style="color:var(--text2)">${s.date}</td>
      </tr>`).join('');
  } catch(e) {
    showToast('error', 'Unable to connect to the server!');
  }
}

// Products page
async function loadProducts(term = '') {
  const url = term ? `${API}/products?q=${encodeURIComponent(term)}` : `${API}/products`;
  allProducts = await fetch(url).then(r => r.json());
  renderProductsTable(allProducts);
}

function renderProductsTable(products) {
  const tbody = document.getElementById('products-tbody');
  tbody.innerHTML = products.length === 0 ? emptyRow('No products found', 7) :
    products.map(p => {
      const pct = Math.min(100, Math.round((p.stock / (p.minStock * 3)) * 100));
      const cls = p.stock <= p.minStock ? 'low' : p.stock <= p.minStock * 2 ? 'medium' : '';
      const stockBadge = p.stock <= p.minStock
        ? `<span class="badge badge-red">Low</span>`
        : `<span class="badge badge-green">OK</span>`;
      return `<tr>
        <td style="color:var(--text3);font-size:11px">#${p.id}</td>
        <td><strong>${p.name}</strong></td>
        <td><span class="badge badge-blue">${p.category}</span></td>
        <td style="color:var(--accent2)">₹${formatNum(p.price)}</td>
        <td>
          <div class="stock-bar">
            <div class="stock-progress">
              <div class="stock-fill ${cls}" style="width:${pct}%"></div>
            </div>
            <span style="font-size:12px;min-width:30px">${p.stock}</span>
            ${stockBadge}
          </div>
        </td>
        <td style="color:var(--text3);font-size:12px">Min: ${p.minStock}</td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="openRestock('${p.id}','${escQ(p.name)}',${p.stock})">📦 Restock</button>
          <button class="btn btn-danger btn-sm" onclick="deleteProduct('${p.id}','${escQ(p.name)}')">🗑️</button>
        </td>
      </tr>`;
    }).join('');
}

// Sales page — product dropdown
async function loadSalesPage() {
  allProducts = await fetch(`${API}/products`).then(r => r.json());
  const avail = allProducts.filter(p => p.stock > 0);
  const sel   = document.getElementById('sale-product-select');
  sel.innerHTML = avail.length === 0
    ? '<option>No products available</option>'
    : avail.map(p => `<option value="${p.id}">${p.name} — ₹${formatNum(p.price)} (${p.stock} left)</option>`).join('');
  sel.onchange = () => updateSaleInfo(avail, sel.value);
  updateSaleInfo(avail, sel.value);
}

function updateSaleInfo(products, id) {
  const p   = products.find(p => p.id == id);
  const div = document.getElementById('sale-info');
  if (!p) { div.textContent = 'Select a product.'; return; }
  div.innerHTML = `
    <div><strong>${p.name}</strong></div>
    <div style="margin-top:4px">Price: <strong style="color:var(--accent2)">₹${formatNum(p.price)}</strong> &nbsp;|&nbsp; 
    Available Stock: <strong style="color:var(--green)">${p.stock}</strong></div>`;
}

// History page
async function loadHistory() {
  const sales = await fetch(`${API}/sales`).then(r => r.json());
  const tbody = document.getElementById('history-tbody');
  const reversed = [...sales].reverse();
  tbody.innerHTML = reversed.length === 0 ? emptyRow('No sales yet', 5) :
    reversed.map(s => `<tr>
      <td style="color:var(--text3)">#${s.id}</td>
      <td><strong>${s.productName}</strong></td>
      <td style="color:var(--text2)">${s.quantity} units</td>
      <td style="color:var(--green)">₹${formatNum(s.totalPrice)}</td>
      <td style="color:var(--text2)">${s.date}</td>
    </tr>`).join('');
}

// ─── ACTIONS ───────────────────────────────────────────────────────────────────

// Product add karo
async function addProduct() {
  const name     = document.getElementById('add-name').value.trim();
  const category = document.getElementById('add-category').value;
  const price    = document.getElementById('add-price').value;
  const stock    = document.getElementById('add-stock').value;
  const minStock = document.getElementById('add-minstock').value;

  if (!name || !price || !stock) return showToast('error', 'Name, Price and stock are compulsory!');

  const res  = await fetch(`${API}/products`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, category, price, stock, minStock })
  });
  const data = await res.json();
  if (data.error) return showToast('error', data.error);

  showToast('success', `"${name}" added!`);
  closeModal('modal-add-product');
  document.getElementById('add-name').value = '';
  document.getElementById('add-price').value = '';
  document.getElementById('add-stock').value = '';
  loadProducts();
}

// Product delete karo
async function deleteProduct(id, name) {
  if (!confirm(`"${name}" Do you want to delete it?`)) return;
  const res  = await fetch(`${API}/products/${id}`, { method: 'DELETE' });
  const data = await res.json();
  if (data.error) return showToast('error', data.error);
  showToast('success', `"${name}" deleted!`);
  loadProducts();
}

// Restock modal
function openRestock(id, name, currentStock) {
  document.getElementById('restock-id').value    = id;
  document.getElementById('restock-name').value  = name;
  document.getElementById('restock-stock').value = currentStock;
  openModal('modal-restock');
}

async function updateStock() {
  const id    = document.getElementById('restock-id').value;
  const stock = document.getElementById('restock-stock').value;
  const res   = await fetch(`${API}/products/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ stock })
  });
  const data = await res.json();
  if (data.error) return showToast('error', data.error);
  showToast('success', 'Stock updated!');
  closeModal('modal-restock');
  loadProducts();
}

// Sale karo
async function makeSale() {
  const productId = document.getElementById('sale-product-select').value;
  const quantity  = document.getElementById('sale-quantity').value;
  if (!productId || !quantity) return showToast('error', 'Plzz select product and quantity!');

  const res  = await fetch(`${API}/sales`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ productId, quantity })
  });
  const data = await res.json();
  if (data.error) return showToast('error', data.error);

  showToast('success', `Sale complete! Revenue of ₹${formatNum(data.totalPrice)}`);
  document.getElementById('sale-quantity').value = '1';
  loadSalesPage();
}

// ─── SEARCH ────────────────────────────────────────────────────────────────────

let searchTimer;
function searchProducts() {
  clearTimeout(searchTimer);
  searchTimer = setTimeout(() => {
    loadProducts(document.getElementById('product-search').value);
  }, 300);
}

// ─── MODAL HELPERS ─────────────────────────────────────────────────────────────

function openModal(id)  { document.getElementById(id).classList.add('show'); }
function closeModal(id) { document.getElementById(id).classList.remove('show'); }

document.querySelectorAll('.modal-overlay').forEach(overlay => {
  overlay.addEventListener('click', e => {
    if (e.target === overlay) overlay.classList.remove('show');
  });
});

// ─── UI HELPERS ────────────────────────────────────────────────────────────────

function formatNum(n) {
  return Number(n).toLocaleString('en-IN', { maximumFractionDigits: 2 });
}

function emptyRow(msg, cols) {
  return `<tr><td colspan="${cols}">
    <div class="empty-state"><div class="emoji">📭</div><p>${msg}</p></div>
  </td></tr>`;
}

function escQ(str) {
  return str ? str.replace(/'/g, "\\'").replace(/"/g, '&quot;') : '';
}

function showToast(type, msg) {
  const c = document.getElementById('toast-container');
  const t = document.createElement('div');
  t.className = `toast ${type}`;
  t.innerHTML = `${type === 'success' ? '✅' : '❌'} ${msg}`;
  c.appendChild(t);
  setTimeout(() => t.remove(), 3500);
}

// ─── INIT ──────────────────────────────────────────────────────────────────────
loadDashboard();
document.getElementById('topbar-btn').style.display = 'none';
