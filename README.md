# Purchezo — Shop the Flow (Java E-Commerce Platform)

Full-stack e-commerce web application powered by a zero-dependency **Java 27** HTTP REST backend (`com.sun.net.httpserver.HttpServer`) and a modern responsive storefront frontend.

## Quick Start

```powershell
cd C:\Users\Dell\.gemini\antigravity\scratch\purchezo-web
.\run.ps1
```

Then open **http://localhost:8080** in your browser.

## Key Features
- **Java REST API (`/api/*`)**: Multi-threaded virtual-thread HTTP server with CORS, JSON codec, and persistent `data/purchezo_db.json`.
- **Storefront Catalog**: 30 curated essentials across 6 categories (`Electronics`, `Fashion`, `Beauty`, `Home`, `Sports`, `Accessories`) with live search, price filters, sorting, and wishlist.
- **Server-Validated Cart & Checkout**: Real-time stock checks, promo codes (`FLOW10`, `WELCOME15`, `PURCHEZO20`), automatic free shipping at $100+, 8% tax calculation, and atomic inventory deduction.
- **Order Tracking & Reviews**: Look up orders (e.g., `PRZ-1001`, `PRZ-1002`) with live fulfillment stepper and submit product reviews.
- **Customer Auth & Admin Studio**: Salted SHA-256 authentication (`admin@purchezo.com` / `admin123`, `alex@purchezo.com` / `flow123`) with KPI dashboard, order status updates, and product CRUD.
