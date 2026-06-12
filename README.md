# 📦 InventoryMS — Inventory Management System

A simple full-stack Inventory Management System built with **Vanilla JavaScript** (Frontend) and **Java HTTP Server** (Backend). No frameworks, no databases — pure Java + JS!

---

## 🚀 Features

- 📊 **Dashboard** — Total products, stock, revenue, sales stats
- ⚠️ **Low Stock Alerts** — Auto-alert jab stock minimum se kam ho
- 📦 **Product Management** — Add, delete, restock products
- 💰 **Sales** — Product sell karo, stock auto-update hoga
- 📋 **Sales History** — Saari transactions ka record
- 🔍 **Search** — Name ya category se product dhundo

---

## 🛠️ Tech Stack

| Layer | Technology |
|-------|-----------|
| Frontend | HTML, CSS, JavaScript |
| Backend | Java (Built-in HTTP Server) |
| Database | In-Memory (Java Collections) |

---

## 📁 Project Structure

```
Inventory System/
├── Backend/
│   ├── InventoryServer.java   # HTTP Server (Port 8080)
│   └── Store.java             # In-memory data store
├── Frontend/
│   ├── index.html             # Main UI
│   ├── style.css              # Styling
│   └── script.js              # API calls & logic
├── .gitignore
└── README.md
```

---

## ⚙️ How to Run

### Step 1 — Backend Compile Karo
```bash
cd Backend
javac InventoryServer.java Store.java
```

### Step 2 — Server Start Karo
```bash
java InventoryServer
```

Terminal mein yeh dikhega:
```
====================================
  Inventory Management System
  Server started on port 8080
  Open: http://localhost:8080
====================================
```

### Step 3 — Browser Mein Open Karo
```
http://localhost:8080
```

> ⚠️ `127.0.0.1:5500` se mat kholo — hamesha `localhost:8080` use karo!

---

## 📡 API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/products` | Saare products |
| POST | `/api/products` | Naya product add |
| PUT | `/api/products/{id}` | Stock update |
| DELETE | `/api/products/{id}` | Product delete |
| GET | `/api/products/lowstock` | Low stock products |
| GET | `/api/sales` | Saali sales history |
| POST | `/api/sales` | Nai sale karo |
| GET | `/api/stats` | Dashboard stats |

---

## 📝 Note

Data **in-memory** store hota hai — server band karne pe data reset ho jata hai. Permanent storage ke liye database (MySQL, SQLite) add karna hoga.