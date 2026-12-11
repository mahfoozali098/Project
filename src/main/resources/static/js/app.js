/**
 * Purchezo — Shop the Flow
 * Frontend application powered by the Java REST backend.
 */
(() => {
  'use strict';

  const CATEGORY_ICONS = {
    Electronics: '🎧',
    Fashion: '🧥',
    Beauty: '✨',
    Home: '🏺',
    Sports: '🏃',
    Accessories: '⌚'
  };

  const FALLBACK_SVG =
    'data:image/svg+xml;utf8,' +
    encodeURIComponent(
      `<svg xmlns="http://www.w3.org/2000/svg" width="600" height="450" viewBox="0 0 600 450">
        <defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#e0f2fe"/><stop offset="100%" stop-color="#ccfbf1"/></linearGradient></defs>
        <rect width="600" height="450" fill="url(#g)"/>
        <text x="50%" y="50%" text-anchor="middle" dominant-baseline="middle" font-family="sans-serif" font-size="28" font-weight="700" fill="#0f766e">Purchezo Essential</text>
      </svg>`
    );

  const state = {
    view: 'home',
    categories: [],
    products: [],
    shopProducts: [],
    shopFilters: {
      category: 'All',
      search: '',
      price: '',
      sort: 'featured',
      inStock: false,
      wishlistOnly: false
    },
    cart: loadJson('purchezo_cart', []), // [{ productId, quantity }]
    couponCode: localStorage.getItem('purchezo_coupon') || '',
    quote: null,
    wishlist: new Set(loadJson('purchezo_wishlist', [])),
    token: localStorage.getItem('purchezo_token') || '',
    user: loadJson('purchezo_user', null),
    adminTab: 'orders'
  };

  function loadJson(key, fallback) {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch {
      return fallback;
    }
  }

  function saveCart() {
    localStorage.setItem('purchezo_cart', JSON.stringify(state.cart));
  }

  function saveWishlist() {
    localStorage.setItem('purchezo_wishlist', JSON.stringify([...state.wishlist]));
  }

  function esc(str) {
    if (str === null || str === undefined) return '';
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function fmt(n) {
    return '$' + Number(n || 0).toFixed(2);
  }

  function toast(message, type = 'success') {
    const stack = document.getElementById('toastStack');
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.textContent = message;
    stack.appendChild(el);
    setTimeout(() => {
      el.style.opacity = '0';
      el.style.transition = 'opacity 0.25s';
      setTimeout(() => el.remove(), 260);
    }, 3000);
  }

  async function api(path, options = {}) {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    if (state.token) {
      headers['Authorization'] = `Bearer ${state.token}`;
    }
    const res = await fetch(path, Object.assign({}, options, { headers }));
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(data.error || `Request failed (${res.status})`);
    }
    return data;
  }

  // ==================== NAVIGATION & INIT ====================

  async function init() {
    bindGlobalEvents();
    await verifySession();
    await Promise.all([loadHealth(), loadCategories(), loadHomeData()]);
    await refreshCartQuote();
    updateWishlistBadge();
    updateAccountUI();

    const hash = window.location.hash.replace('#', '');
    if (['home', 'shop', 'track', 'about', 'admin'].includes(hash)) {
      navigate(hash, false);
    }
  }

  async function verifySession() {
    if (!state.token) return;
    try {
      const data = await api('/api/auth/me');
      state.user = data.user;
      localStorage.setItem('purchezo_user', JSON.stringify(state.user));
    } catch {
      state.token = '';
      state.user = null;
      localStorage.removeItem('purchezo_token');
      localStorage.removeItem('purchezo_user');
    }
  }

  function navigate(view, updateHash = true) {
    state.view = view;
    document.querySelectorAll('.view').forEach((v) => v.classList.remove('active'));
    const target = document.getElementById(`view-${view}`);
    if (target) target.classList.add('active');

    document.querySelectorAll('.nav-link').forEach((a) => {
      a.classList.toggle('active', a.dataset.nav === view);
    });
    document.getElementById('mobileNav').hidden = true;
    if (updateHash) window.location.hash = view;
    window.scrollTo({ top: 0, behavior: 'smooth' });

    if (view === 'shop') loadShopProducts();
    if (view === 'track') loadMyOrders();
    if (view === 'admin') loadAdminStudio();
  }

  async function loadHealth() {
    const pill = document.getElementById('serverHealthPill');
    try {
      const h = await api('/api/health');
      document.getElementById('javaBadge').textContent = (h.javaVersion || '27').split('.')[0];
      pill.textContent = `● Java ${h.javaVersion} API Online`;
    } catch {
      pill.textContent = '● Backend Offline';
    }
  }

  async function loadCategories() {
    const data = await api('/api/categories');
    state.categories = data.categories || [];
    renderHomeCategories();
    renderShopCategoryPills();
  }

  async function loadHomeData() {
    const [allRes, featRes] = await Promise.all([
      api('/api/products?limit=100'),
      api('/api/products?featured=true&limit=8')
    ]);
    state.products = allRes.products || [];
    document.getElementById('metricProducts').textContent = `${allRes.total || state.products.length}+`;

    const featured = featRes.products || [];
    renderHeroShowcase(featured[0] || state.products[0]);
    renderProductsGrid(document.getElementById('homeFeaturedGrid'), featured.slice(0, 8));
  }

  // ==================== RENDERING ====================

  function renderHeroShowcase(product) {
    const box = document.getElementById('heroShowcase');
    if (!product) return;
    box.innerHTML = `
      <div class="hero-showcase-card">
        <img class="hero-showcase-img" src="${esc(product.image)}" alt="${esc(product.name)}" onerror="this.src='${FALLBACK_SVG}'" />
        <div class="hero-showcase-body">
          <div class="product-cat-row">
            <span class="eyebrow">${esc(product.category)} Spotlight</span>
            <span>★ ${product.rating} (${product.reviewsCount})</span>
          </div>
          <h3>${esc(product.name)}</h3>
          <p class="muted small">${esc(product.description)}</p>
          <div class="product-price-row">
            <span class="price-now">${fmt(product.price)}</span>
            ${product.originalPrice > product.price ? `<span class="price-old">${fmt(product.originalPrice)}</span>` : ''}
          </div>
          <div class="product-actions">
            <button class="btn btn-primary" data-add-cart="${product.id}">Add to Bag</button>
            <button class="btn btn-outline" data-view-product="${product.id}">Quick View</button>
          </div>
        </div>
      </div>
    `;
  }

  function renderHomeCategories() {
    const grid = document.getElementById('homeCategoriesGrid');
    grid.innerHTML = state.categories
      .map(
        (cat) => `
      <div class="category-card" data-open-category="${esc(cat.name)}">
        <div class="cat-emoji">${CATEGORY_ICONS[cat.name] || '🛍️'}</div>
        <h3>${esc(cat.name)}</h3>
        <span>${cat.count} products</span>
      </div>`
      )
      .join('');
  }

  function renderShopCategoryPills() {
    const wrap = document.getElementById('shopCategoryPills');
    const cats = ['All', ...state.categories.map((c) => c.name)];
    wrap.innerHTML = cats
      .map(
        (c) =>
          `<button class="pill-btn ${state.shopFilters.category === c ? 'active' : ''}" data-shop-cat="${esc(c)}">${esc(c)}</button>`
      )
      .join('');
  }

  function renderProductsGrid(container, list) {
    if (!list.length) {
      container.innerHTML = `<div class="card" style="grid-column: 1 / -1; text-align:center;">
        <h3>No products matched your filters</h3>
        <p class="muted">Try clearing your search query or switching categories.</p>
      </div>`;
      return;
    }

    container.innerHTML = list
      .map((p) => {
        const discountPct =
          p.originalPrice > p.price ? Math.round(((p.originalPrice - p.price) / p.originalPrice) * 100) : 0;
        const wished = state.wishlist.has(p.id);
        return `
        <article class="product-card">
          <div class="product-media" data-view-product="${p.id}">
            <img src="${esc(p.image)}" alt="${esc(p.name)}" loading="lazy" onerror="this.src='${FALLBACK_SVG}'" />
            ${p.badge ? `<span class="product-badge">${esc(p.badge)}</span>` : ''}
            ${discountPct > 0 ? `<span class="discount-badge">-${discountPct}%</span>` : ''}
            <button class="wish-btn ${wished ? 'active' : ''}" data-toggle-wish="${p.id}" title="Save to wishlist" aria-label="Save to wishlist">
              ${wished ? '♥' : '♡'}
            </button>
          </div>
          <div class="product-body">
            <div class="product-cat-row">
              <span>${esc(p.category)}</span>
              <span>${p.stock > 0 ? `${p.stock} in stock` : 'Out of stock'}</span>
            </div>
            <h3 class="product-title" data-view-product="${p.id}">${esc(p.name)}</h3>
            <div class="product-rating">★ ${p.rating.toFixed(1)} <span class="muted">(${p.reviewsCount})</span></div>
            <div class="product-price-row">
              <span class="price-now">${fmt(p.price)}</span>
              ${p.originalPrice > p.price ? `<span class="price-old">${fmt(p.originalPrice)}</span>` : ''}
            </div>
            <div class="product-actions">
              <button class="btn btn-primary btn-sm" style="flex:1" data-add-cart="${p.id}" ${p.stock <= 0 ? 'disabled' : ''}>
                ${p.stock > 0 ? 'Add to Bag' : 'Sold Out'}
              </button>
              <button class="btn btn-outline btn-sm" data-view-product="${p.id}">Details</button>
            </div>
          </div>
        </article>`;
      })
      .join('');
  }

  // ==================== SHOP FILTERING ====================

  async function loadShopProducts() {
    const params = new URLSearchParams();
    if (state.shopFilters.category && state.shopFilters.category !== 'All') {
      params.set('category', state.shopFilters.category);
    }
    if (state.shopFilters.search) params.set('search', state.shopFilters.search);
    if (state.shopFilters.sort) params.set('sort', state.shopFilters.sort);
    if (state.shopFilters.inStock) params.set('inStock', 'true');
    if (state.shopFilters.price) {
      const [min, max] = state.shopFilters.price.split('-');
      if (min) params.set('minPrice', min);
      if (max) params.set('maxPrice', max);
    }

    const res = await api(`/api/products?${params.toString()}`);
    let list = res.products || [];
    if (state.shopFilters.wishlistOnly) {
      list = list.filter((p) => state.wishlist.has(p.id));
    }
    state.shopProducts = list;
    document.getElementById('shopResultsMeta').textContent = `Showing ${list.length} product${list.length === 1 ? '' : 's'}${
      state.shopFilters.category !== 'All' ? ` in ${state.shopFilters.category}` : ''
    }`;
    renderShopCategoryPills();
    renderProductsGrid(document.getElementById('shopProductsGrid'), list);
  }

  // ==================== PRODUCT DETAIL & REVIEWS ====================

  async function openProductModal(productId) {
    const modal = document.getElementById('productModalBackdrop');
    const body = document.getElementById('productModalBody');
    modal.hidden = false;
    body.innerHTML = '<p class="muted">Loading product details...</p>';

    try {
      const data = await api(`/api/products/${productId}`);
      const p = data.product;
      const reviews = data.reviews || [];

      body.innerHTML = `
        <div class="detail-grid">
          <div>
            <img class="detail-img" src="${esc(p.image)}" alt="${esc(p.name)}" onerror="this.src='${FALLBACK_SVG}'" />
          </div>
          <div>
            <span class="eyebrow">${esc(p.category)} • ${esc(p.sku)}</span>
            <h2>${esc(p.name)}</h2>
            <div class="product-rating">★ ${p.rating.toFixed(1)} (${p.reviewsCount} reviews) • <strong>${p.stock > 0 ? `${p.stock} available` : 'Out of stock'}</strong></div>
            <div class="product-price-row">
              <span class="price-now" style="font-size:1.5rem">${fmt(p.price)}</span>
              ${p.originalPrice > p.price ? `<span class="price-old">${fmt(p.originalPrice)}</span>` : ''}
            </div>
            <p class="muted">${esc(p.description)}</p>
            ${
              p.features && p.features.length
                ? `<ul class="feature-list">${p.features.map((f) => `<li>${esc(f)}</li>`).join('')}</ul>`
                : ''
            }
            <div style="display:flex; gap:10px; align-items:center; margin-top:18px;">
              <input id="detailQtyInput" type="number" min="1" max="${Math.max(1, p.stock)}" value="1" style="width:76px; height:42px; padding:0 10px; border-radius:10px; border:1px solid var(--border);" />
              <button class="btn btn-primary" id="detailAddBtn" ${p.stock <= 0 ? 'disabled' : ''}>Add to Bag</button>
              <button class="btn btn-outline" data-toggle-wish="${p.id}">${state.wishlist.has(p.id) ? '♥ Saved' : '♡ Save'}</button>
            </div>
          </div>
        </div>

        <div class="reviews-section">
          <h3>Customer Reviews (${reviews.length})</h3>
          <form id="newReviewForm" class="card" style="margin-bottom:16px; background:var(--bg);">
            <div class="form-row-2">
              <div class="field">
                <label for="revAuthor">Your Name</label>
                <input id="revAuthor" type="text" value="${esc(state.user ? state.user.name : '')}" placeholder="Alex M." required />
              </div>
              <div class="field">
                <label for="revRating">Rating</label>
                <select id="revRating">
                  <option value="5">★★★★★ (5/5)</option>
                  <option value="4">★★★★☆ (4/5)</option>
                  <option value="3">★★★☆☆ (3/5)</option>
                  <option value="2">★★☆☆☆ (2/5)</option>
                  <option value="1">★☆☆☆☆ (1/5)</option>
                </select>
              </div>
            </div>
            <div class="field" style="margin-top:10px;">
              <label for="revComment">Your Review</label>
              <textarea id="revComment" rows="2" placeholder="Share your experience with this product..." required></textarea>
            </div>
            <button type="submit" class="btn btn-outline btn-sm" style="margin-top:10px;">Post Review</button>
          </form>

          <div id="reviewsList">
            ${
              reviews.length
                ? reviews
                    .map(
                      (r) => `
                  <div class="review-item">
                    <div style="display:flex; justify-content:space-between; margin-bottom:4px;">
                      <strong>${esc(r.authorName)}</strong>
                      <span style="color:#b45309; font-weight:700;">${'★'.repeat(r.rating)}${'☆'.repeat(5 - r.rating)}</span>
                    </div>
                    <p style="margin:0;" class="small">${esc(r.comment)}</p>
                  </div>`
                    )
                    .join('')
                : '<p class="muted small">Be the first to review this essential.</p>'
            }
          </div>
        </div>
      `;

      document.getElementById('detailAddBtn').addEventListener('click', () => {
        const qty = Math.max(1, parseInt(document.getElementById('detailQtyInput').value || '1', 10));
        addToCart(p.id, qty);
        modal.hidden = true;
        openCartDrawer();
      });

      document.getElementById('newReviewForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
          await api(`/api/products/${p.id}/reviews`, {
            method: 'POST',
            body: JSON.stringify({
              authorName: document.getElementById('revAuthor').value,
              rating: Number(document.getElementById('revRating').value),
              comment: document.getElementById('revComment').value
            })
          });
          toast('Review published! Thank you.');
          await openProductModal(p.id);
          loadHomeData();
          if (state.view === 'shop') loadShopProducts();
        } catch (err) {
          toast(err.message, 'error');
        }
      });
    } catch (err) {
      body.innerHTML = `<p class="muted">${esc(err.message)}</p>`;
    }
  }

  // ==================== CART & SERVER QUOTE ====================

  function addToCart(productId, qty = 1) {
    const existing = state.cart.find((i) => i.productId === productId);
    if (existing) {
      existing.quantity += qty;
    } else {
      state.cart.push({ productId, quantity: qty });
    }
    saveCart();
    refreshCartQuote();
    toast('Added to your bag');
  }

  function updateCartQty(productId, delta) {
    const item = state.cart.find((i) => i.productId === productId);
    if (!item) return;
    item.quantity += delta;
    if (item.quantity <= 0) {
      state.cart = state.cart.filter((i) => i.productId !== productId);
    }
    saveCart();
    refreshCartQuote();
  }

  async function refreshCartQuote() {
    const count = state.cart.reduce((sum, i) => sum + i.quantity, 0);
    document.getElementById('cartBadge').textContent = String(count);

    try {
      const quote = await api('/api/cart/quote', {
        method: 'POST',
        body: JSON.stringify({
          items: state.cart,
          couponCode: state.couponCode
        })
      });
      state.quote = quote;
      // Sync capped cart quantities if server adjusted for stock
      state.cart = (quote.items || []).map((i) => ({ productId: i.productId, quantity: i.quantity }));
      saveCart();
      renderCartDrawer();
    } catch (err) {
      console.error('Quote failed:', err);
    }
  }

  function renderCartDrawer() {
    const q = state.quote || { items: [], subtotal: 0, discount: 0, shippingFee: 0, tax: 0, total: 0, freeShippingThreshold: 100 };
    const totalQty = (q.items || []).reduce((s, i) => s + i.quantity, 0);
    document.getElementById('cartBadge').textContent = String(totalQty);
    document.getElementById('drawerItemCount').textContent = `${totalQty} item${totalQty === 1 ? '' : 's'}`;

    const shipBanner = document.getElementById('freeShipBanner');
    const remaining = Math.max(0, (q.freeShippingThreshold || 100) - ((q.subtotal || 0) - (q.discount || 0)));
    if ((q.subtotal || 0) === 0) {
      shipBanner.textContent = 'Free express shipping on orders over $100!';
    } else if (remaining === 0) {
      shipBanner.textContent = '✓ You unlocked FREE express shipping!';
    } else {
      shipBanner.textContent = `Add ${fmt(remaining)} more for FREE express shipping`;
    }

    const container = document.getElementById('cartItemsContainer');
    if (!q.items || !q.items.length) {
      container.innerHTML = `<div style="text-align:center; padding:36px 12px;">
        <p class="muted">Your shopping bag is currently empty.</p>
        <button class="btn btn-primary btn-sm" id="emptyCartShopBtn">Browse Catalog</button>
      </div>`;
      const btn = document.getElementById('emptyCartShopBtn');
      if (btn) btn.addEventListener('click', () => { closeCartDrawer(); navigate('shop'); });
    } else {
      container.innerHTML = q.items
        .map(
          (item) => `
        <div class="cart-item">
          <img src="${esc(item.image)}" alt="${esc(item.productName)}" onerror="this.src='${FALLBACK_SVG}'" />
          <div>
            <strong class="small">${esc(item.productName)}</strong>
            <div class="muted small">${fmt(item.unitPrice)} each</div>
            <div class="qty-control">
              <button data-cart-dec="${item.productId}">−</button>
              <span>${item.quantity}</span>
              <button data-cart-inc="${item.productId}">+</button>
            </div>
          </div>
          <div style="text-align:right;">
            <strong>${fmt(item.lineTotal)}</strong>
          </div>
        </div>`
        )
        .join('');
    }

    document.getElementById('cartCouponInput').value = state.couponCode;
    document.getElementById('couponFeedback').textContent = q.couponMessage || '';

    document.getElementById('cartQuoteLines').innerHTML = `
      <div class="quote-line"><span>Subtotal</span><span>${fmt(q.subtotal)}</span></div>
      ${q.discount > 0 ? `<div class="quote-line" style="color:var(--lagoon-dark)"><span>Discount (${esc(q.appliedCoupon)})</span><span>−${fmt(q.discount)}</span></div>` : ''}
      <div class="quote-line"><span>Shipping</span><span>${q.shippingFee === 0 && q.subtotal > 0 ? 'FREE' : fmt(q.shippingFee)}</span></div>
      <div class="quote-line"><span>Estimated Tax (8%)</span><span>${fmt(q.tax)}</span></div>
      <div class="quote-line quote-total"><span>Total</span><span>${fmt(q.total)}</span></div>
    `;

    document.getElementById('proceedCheckoutBtn').disabled = !(q.items && q.items.length);
  }

  function openCartDrawer() {
    document.getElementById('cartBackdrop').hidden = false;
    document.getElementById('cartDrawer').hidden = false;
    refreshCartQuote();
  }

  function closeCartDrawer() {
    document.getElementById('cartBackdrop').hidden = true;
    document.getElementById('cartDrawer').hidden = true;
  }

  // ==================== CHECKOUT ====================

  function openCheckoutModal() {
    closeCartDrawer();
    const q = state.quote;
    if (!q || !q.items || !q.items.length) return;

    const backdrop = document.getElementById('checkoutModalBackdrop');
    const body = document.getElementById('checkoutModalBody');
    backdrop.hidden = false;

    body.innerHTML = `
      <span class="eyebrow">Secure Purchezo Checkout</span>
      <h2>Complete Your Order</h2>
      <div class="detail-grid" style="margin-top:16px;">
        <form id="checkoutForm" class="stack-form">
          <div class="field">
            <label for="coName">Full Name</label>
            <input id="coName" type="text" required value="${esc(state.user ? state.user.name : '')}" placeholder="Alex Mercer" />
          </div>
          <div class="form-row-2">
            <div class="field">
              <label for="coEmail">Email Address</label>
              <input id="coEmail" type="email" required value="${esc(state.user ? state.user.email : '')}" placeholder="alex@purchezo.com" />
            </div>
            <div class="field">
              <label for="coPhone">Phone</label>
              <input id="coPhone" type="tel" placeholder="+1 (555) 123-4567" />
            </div>
          </div>
          <div class="field">
            <label for="coAddress">Street Address</label>
            <input id="coAddress" type="text" required placeholder="420 Lagoon Blvd, Apt 4B" />
          </div>
          <div class="form-row-2">
            <div class="field">
              <label for="coCity">City</label>
              <input id="coCity" type="text" required placeholder="San Francisco" />
            </div>
            <div class="field">
              <label for="coPostal">Postal Code</label>
              <input id="coPostal" type="text" required placeholder="94107" />
            </div>
          </div>
          <div class="form-row-2">
            <div class="field">
              <label for="coCountry">Country</label>
              <input id="coCountry" type="text" value="United States" required />
            </div>
            <div class="field">
              <label for="coPayment">Payment Method</label>
              <select id="coPayment">
                <option value="Card •••• 4242">Credit / Debit Card</option>
                <option value="Purchezo Pay">Purchezo Pay Instant</option>
                <option value="Cash on Delivery">Cash on Delivery</option>
              </select>
            </div>
          </div>
          <button type="submit" class="btn btn-primary btn-lg">Place Order • ${fmt(q.total)}</button>
        </form>

        <div class="card" style="background:var(--bg);">
          <h3>Order Summary</h3>
          <div style="display:flex; flex-direction:column; gap:10px; margin:12px 0;">
            ${q.items
              .map(
                (i) => `
              <div style="display:flex; justify-content:space-between; font-size:0.88rem;">
                <span>${esc(i.productName)} × ${i.quantity}</span>
                <strong>${fmt(i.lineTotal)}</strong>
              </div>`
              )
              .join('')}
          </div>
          <div class="quote-lines" style="border-top:1px solid var(--border); padding-top:10px;">
            <div class="quote-line"><span>Subtotal</span><span>${fmt(q.subtotal)}</span></div>
            ${q.discount > 0 ? `<div class="quote-line"><span>Coupon (${esc(q.appliedCoupon)})</span><span>−${fmt(q.discount)}</span></div>` : ''}
            <div class="quote-line"><span>Shipping</span><span>${q.shippingFee === 0 ? 'FREE' : fmt(q.shippingFee)}</span></div>
            <div class="quote-line"><span>Tax</span><span>${fmt(q.tax)}</span></div>
            <div class="quote-line quote-total"><span>Total Due</span><span>${fmt(q.total)}</span></div>
          </div>
        </div>
      </div>
    `;

    document.getElementById('checkoutForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const res = await api('/api/orders', {
          method: 'POST',
          body: JSON.stringify({
            customerName: document.getElementById('coName').value,
            email: document.getElementById('coEmail').value,
            phone: document.getElementById('coPhone').value,
            address: document.getElementById('coAddress').value,
            city: document.getElementById('coCity').value,
            postalCode: document.getElementById('coPostal').value,
            country: document.getElementById('coCountry').value,
            paymentMethod: document.getElementById('coPayment').value,
            couponCode: state.couponCode,
            items: state.cart
          })
        });

        const order = res.order;
        state.cart = [];
        state.couponCode = '';
        localStorage.removeItem('purchezo_coupon');
        saveCart();
        await refreshCartQuote();
        await loadHomeData();

        body.innerHTML = `
          <div style="text-align:center; padding:18px 8px;">
            <div style="font-size:2.6rem;">🎉</div>
            <span class="eyebrow">Order Confirmed</span>
            <h2>Thank you, ${esc(order.customerName)}!</h2>
            <p class="muted">Your order <strong>${esc(order.id)}</strong> has been recorded in the Purchezo Java backend.</p>
            <div class="card" style="max-width:460px; margin:18px auto; text-align:left; background:var(--bg);">
              <div class="quote-line"><span>Order ID</span><strong>${esc(order.id)}</strong></div>
              <div class="quote-line"><span>Status</span><span class="status-pill status-${esc(order.status)}">${esc(order.status)}</span></div>
              <div class="quote-line"><span>Total Charged</span><strong>${fmt(order.total)}</strong></div>
              <div class="quote-line"><span>Deliver To</span><span>${esc(order.address)}, ${esc(order.city)}</span></div>
            </div>
            <button class="btn btn-primary" id="trackPlacedOrderBtn">Track Order ${esc(order.id)}</button>
          </div>
        `;
        document.getElementById('trackPlacedOrderBtn').addEventListener('click', () => {
          backdrop.hidden = true;
          navigate('track');
          document.getElementById('trackOrderInput').value = order.id;
          lookupOrder(order.id);
        });
      } catch (err) {
        toast(err.message, 'error');
      }
    });
  }

  // ==================== ORDER TRACKING ====================

  async function lookupOrder(orderId) {
    const out = document.getElementById('trackOrderResult');
    out.innerHTML = '<div class="card"><p class="muted">Looking up order...</p></div>';
    try {
      const data = await api(`/api/orders/${encodeURIComponent(orderId.trim())}`);
      out.innerHTML = renderOrderReceiptCard(data.order);
    } catch (err) {
      out.innerHTML = `<div class="card"><p style="color:var(--danger); font-weight:600;">${esc(err.message)}</p></div>`;
    }
  }

  function renderOrderReceiptCard(o) {
    const steps = ['CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED'];
    const idx = steps.indexOf(o.status);
    return `
      <div class="card">
        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px;">
          <div>
            <span class="eyebrow">Order Receipt</span>
            <h3>${esc(o.id)} — ${esc(o.customerName)}</h3>
            <small class="muted">Placed ${esc(o.createdAt)} • ${esc(o.paymentMethod)}</small>
          </div>
          <span class="status-pill status-${esc(o.status)}">${esc(o.status)}</span>
        </div>

        ${
          o.status === 'CANCELLED'
            ? '<p style="color:var(--danger); margin-top:12px;">This order was cancelled.</p>'
            : `<div class="stepper">
                ${steps
                  .map((s, i) => `<div class="step-item ${i <= idx ? 'done' : ''}">${i <= idx ? '✓ ' : ''}${s}</div>`)
                  .join('')}
              </div>`
        }

        <div style="border-top:1px solid var(--border); padding-top:12px;">
          ${(o.items || [])
            .map(
              (it) => `
            <div style="display:flex; justify-content:space-between; padding:6px 0; font-size:0.9rem;">
              <span>${esc(it.productName)} × ${it.quantity}</span>
              <strong>${fmt(it.lineTotal)}</strong>
            </div>`
            )
            .join('')}
        </div>
        <div class="quote-lines" style="border-top:1px solid var(--border); padding-top:10px; margin-top:8px;">
          <div class="quote-line"><span>Subtotal</span><span>${fmt(o.subtotal)}</span></div>
          ${o.discount > 0 ? `<div class="quote-line"><span>Discount</span><span>−${fmt(o.discount)}</span></div>` : ''}
          <div class="quote-line"><span>Shipping</span><span>${o.shippingFee === 0 ? 'FREE' : fmt(o.shippingFee)}</span></div>
          <div class="quote-line"><span>Tax</span><span>${fmt(o.tax)}</span></div>
          <div class="quote-line quote-total"><span>Total</span><span>${fmt(o.total)}</span></div>
        </div>
      </div>
    `;
  }

  async function loadMyOrders() {
    const sec = document.getElementById('myOrdersSection');
    const listEl = document.getElementById('myOrdersList');
    if (!state.user) {
      sec.hidden = true;
      return;
    }
    try {
      const res = await api(`/api/orders?email=${encodeURIComponent(state.user.email)}`);
      const orders = res.orders || [];
      sec.hidden = false;
      listEl.innerHTML = orders.length
        ? orders.map((o) => `<div style="margin-bottom:14px;">${renderOrderReceiptCard(o)}</div>`).join('')
        : '<p class="muted">You have not placed any orders yet.</p>';
    } catch {
      sec.hidden = true;
    }
  }

  // ==================== AUTHENTICATION ====================

  function updateAccountUI() {
    const label = document.getElementById('accountBtnLabel');
    label.textContent = state.user ? state.user.name.split(' ')[0] : 'Sign In';
  }

  function openAuthModal(mode = 'login') {
    const backdrop = document.getElementById('authModalBackdrop');
    const body = document.getElementById('authModalBody');
    backdrop.hidden = false;

    if (state.user) {
      body.innerHTML = `
        <span class="eyebrow">Signed In</span>
        <h2>${esc(state.user.name)}</h2>
        <p class="muted">${esc(state.user.email)} • Role: <strong>${esc(state.user.role)}</strong></p>
        <div class="stack-form" style="margin-top:18px;">
          <button class="btn btn-outline" id="authGoOrdersBtn">View My Orders</button>
          ${state.user.role === 'ADMIN' ? '<button class="btn btn-primary" id="authGoAdminBtn">Open Admin Studio</button>' : ''}
          <button class="btn btn-danger" id="authLogoutBtn">Sign Out</button>
        </div>
      `;
      document.getElementById('authGoOrdersBtn').addEventListener('click', () => {
        backdrop.hidden = true;
        navigate('track');
      });
      const adminBtn = document.getElementById('authGoAdminBtn');
      if (adminBtn) {
        adminBtn.addEventListener('click', () => {
          backdrop.hidden = true;
          navigate('admin');
        });
      }
      document.getElementById('authLogoutBtn').addEventListener('click', logout);
      return;
    }

    const isReg = mode === 'register';
    body.innerHTML = `
      <span class="eyebrow">Purchezo Account</span>
      <h2>${isReg ? 'Create Account' : 'Welcome Back'}</h2>
      <form id="authForm" class="stack-form" style="margin-top:14px;">
        ${
          isReg
            ? `<div class="field"><label for="authName">Full Name</label><input id="authName" type="text" required placeholder="Alex Mercer" /></div>`
            : ''
        }
        <div class="field">
          <label for="authEmail">Email</label>
          <input id="authEmail" type="email" required placeholder="alex@purchezo.com" />
        </div>
        <div class="field">
          <label for="authPassword">Password</label>
          <input id="authPassword" type="password" required minlength="6" placeholder="••••••••" />
        </div>
        <button type="submit" class="btn btn-primary">${isReg ? 'Create Account' : 'Sign In'}</button>
      </form>
      ${
        !isReg
          ? `<div style="display:flex; gap:8px; margin-top:12px;">
              <button class="btn btn-outline btn-sm" style="flex:1" id="fillDemoCustBtn">Demo Customer</button>
              <button class="btn btn-outline btn-sm" style="flex:1" id="fillDemoAdminBtn">Demo Admin</button>
            </div>`
          : ''
      }
      <p class="small muted" style="margin-top:14px; text-align:center;">
        ${isReg ? 'Already have an account?' : 'New to Purchezo?'}
        <a href="#" id="toggleAuthMode" style="color:var(--lagoon-dark); font-weight:700;">${isReg ? 'Sign In' : 'Create one'}</a>
      </p>
    `;

    document.getElementById('toggleAuthMode').addEventListener('click', (e) => {
      e.preventDefault();
      openAuthModal(isReg ? 'login' : 'register');
    });

    if (!isReg) {
      document.getElementById('fillDemoCustBtn').addEventListener('click', () => {
        document.getElementById('authEmail').value = 'alex@purchezo.com';
        document.getElementById('authPassword').value = 'flow123';
      });
      document.getElementById('fillDemoAdminBtn').addEventListener('click', () => {
        document.getElementById('authEmail').value = 'admin@purchezo.com';
        document.getElementById('authPassword').value = 'admin123';
      });
    }

    document.getElementById('authForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const endpoint = isReg ? '/api/auth/register' : '/api/auth/login';
        const payload = {
          email: document.getElementById('authEmail').value,
          password: document.getElementById('authPassword').value
        };
        if (isReg) payload.name = document.getElementById('authName').value;

        const res = await api(endpoint, { method: 'POST', body: JSON.stringify(payload) });
        state.token = res.token;
        state.user = res.user;
        localStorage.setItem('purchezo_token', state.token);
        localStorage.setItem('purchezo_user', JSON.stringify(state.user));
        updateAccountUI();
        backdrop.hidden = true;
        toast(`Signed in as ${state.user.name}`);
        if (state.view === 'admin') loadAdminStudio();
        if (state.view === 'track') loadMyOrders();
      } catch (err) {
        toast(err.message, 'error');
      }
    });
  }

  async function logout() {
    try { await api('/api/auth/logout', { method: 'POST' }); } catch {}
    state.token = '';
    state.user = null;
    localStorage.removeItem('purchezo_token');
    localStorage.removeItem('purchezo_user');
    updateAccountUI();
    document.getElementById('authModalBackdrop').hidden = true;
    toast('Signed out');
    if (state.view === 'admin') loadAdminStudio();
  }

  // ==================== ADMIN STUDIO ====================

  async function loadAdminStudio() {
    const gate = document.getElementById('adminGate');
    const dash = document.getElementById('adminDashboard');
    if (!state.user || state.user.role !== 'ADMIN') {
      gate.hidden = false;
      dash.hidden = true;
      return;
    }
    gate.hidden = true;
    dash.hidden = false;

    try {
      const [stats, ordersRes, prodRes] = await Promise.all([
        api('/api/admin/dashboard'),
        api('/api/orders'),
        api('/api/products?limit=100')
      ]);

      document.getElementById('adminKpiGrid').innerHTML = `
        <div class="kpi-card"><small>Total Revenue</small><strong>${fmt(stats.totalRevenue)}</strong></div>
        <div class="kpi-card"><small>Total Orders</small><strong>${stats.totalOrders} (${stats.activeOrders} active)</strong></div>
        <div class="kpi-card"><small>Catalog Size</small><strong>${stats.totalProducts} items</strong></div>
        <div class="kpi-card"><small>Low Stock Alerts (≤15)</small><strong>${stats.lowStockCount}</strong></div>
      `;

      renderAdminOrders(ordersRes.orders || []);
      renderAdminInventory(prodRes.products || []);
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  function renderAdminOrders(orders) {
    const el = document.getElementById('adminTabOrders');
    el.innerHTML = `
      <table class="data-table">
        <thead>
          <tr><th>Order ID</th><th>Customer</th><th>Items</th><th>Total</th><th>Status</th><th>Update</th></tr>
        </thead>
        <tbody>
          ${orders
            .map(
              (o) => `
            <tr>
              <td><strong>${esc(o.id)}</strong><br><small class="muted">${esc(o.createdAt.slice(0, 10))}</small></td>
              <td>${esc(o.customerName)}<br><small class="muted">${esc(o.email)}</small></td>
              <td>${(o.items || []).length} item(s)</td>
              <td><strong>${fmt(o.total)}</strong></td>
              <td><span class="status-pill status-${esc(o.status)}">${esc(o.status)}</span></td>
              <td>
                <select class="select-input" data-order-status="${esc(o.id)}">
                  ${['CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED']
                    .map((s) => `<option value="${s}" ${o.status === s ? 'selected' : ''}>${s}</option>`)
                    .join('')}
                </select>
              </td>
            </tr>`
            )
            .join('')}
        </tbody>
      </table>
    `;
  }

  function renderAdminInventory(products) {
    const el = document.getElementById('adminTabInventory');
    el.innerHTML = `
      <table class="data-table">
        <thead>
          <tr><th>SKU</th><th>Product</th><th>Category</th><th>Price</th><th>Stock</th><th>Actions</th></tr>
        </thead>
        <tbody>
          ${products
            .map(
              (p) => `
            <tr>
              <td><code>${esc(p.sku)}</code></td>
              <td><strong>${esc(p.name)}</strong></td>
              <td>${esc(p.category)}</td>
              <td>${fmt(p.price)}</td>
              <td><strong>${p.stock}</strong></td>
              <td style="display:flex; gap:6px;">
                <button class="btn btn-outline btn-sm" data-restock-id="${p.id}" data-restock-val="${p.stock + 10}">+10 Stock</button>
                <button class="btn btn-danger btn-sm" data-delete-prod="${p.id}">Delete</button>
              </td>
            </tr>`
            )
            .join('')}
        </tbody>
      </table>
    `;
  }

  function openNewProductModal() {
    const backdrop = document.getElementById('adminProductBackdrop');
    const body = document.getElementById('adminProductBody');
    backdrop.hidden = false;
    body.innerHTML = `
      <span class="eyebrow">Admin Inventory</span>
      <h2>Add New Purchezo Product</h2>
      <form id="newProductForm" class="stack-form" style="margin-top:14px;">
        <div class="field"><label for="npName">Product Name</label><input id="npName" type="text" required placeholder="Lumen Desk Lamp" /></div>
        <div class="form-row-2">
          <div class="field">
            <label for="npCategory">Category</label>
            <select id="npCategory">
              <option>Electronics</option><option>Fashion</option><option>Beauty</option>
              <option>Home</option><option>Sports</option><option>Accessories</option>
            </select>
          </div>
          <div class="field"><label for="npSku">SKU</label><input id="npSku" type="text" placeholder="PRZ-NEW-701" /></div>
        </div>
        <div class="form-row-2">
          <div class="field"><label for="npPrice">Price ($)</label><input id="npPrice" type="number" step="0.01" required value="79.00" /></div>
          <div class="field"><label for="npStock">Initial Stock</label><input id="npStock" type="number" required value="25" /></div>
        </div>
        <div class="field"><label for="npImage">Image URL</label><input id="npImage" type="url" value="https://images.unsplash.com/photo-1507473885765-e6ed057f782c?w=700&auto=format&fit=crop&q=80" /></div>
        <div class="field"><label for="npDesc">Description</label><textarea id="npDesc" rows="3" required placeholder="Short product description..."></textarea></div>
        <button type="submit" class="btn btn-primary">Create Product</button>
      </form>
    `;

    document.getElementById('newProductForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await api('/api/products', {
          method: 'POST',
          body: JSON.stringify({
            name: document.getElementById('npName').value,
            category: document.getElementById('npCategory').value,
            sku: document.getElementById('npSku').value,
            price: Number(document.getElementById('npPrice').value),
            stock: Number(document.getElementById('npStock').value),
            image: document.getElementById('npImage').value,
            description: document.getElementById('npDesc').value,
            featured: true
          })
        });
        backdrop.hidden = true;
        toast('Product added to catalog!');
        await Promise.all([loadAdminStudio(), loadCategories(), loadHomeData()]);
      } catch (err) {
        toast(err.message, 'error');
      }
    });
  }

  // ==================== WISHLIST & EVENTS ====================

  function toggleWishlist(productId) {
    if (state.wishlist.has(productId)) {
      state.wishlist.delete(productId);
      toast('Removed from wishlist');
    } else {
      state.wishlist.add(productId);
      toast('Saved to wishlist');
    }
    saveWishlist();
    updateWishlistBadge();
    renderProductsGrid(document.getElementById('homeFeaturedGrid'), state.products.filter((p) => p.featured).slice(0, 8));
    if (state.view === 'shop') loadShopProducts();
  }

  function updateWishlistBadge() {
    const badge = document.getElementById('wishlistBadge');
    badge.textContent = String(state.wishlist.size);
    badge.hidden = state.wishlist.size === 0;
  }

  function bindGlobalEvents() {
    // Delegated click handler
    document.addEventListener('click', async (e) => {
      const navEl = e.target.closest('[data-nav]');
      if (navEl) {
        e.preventDefault();
        if (navEl.dataset.cat) {
          state.shopFilters.category = navEl.dataset.cat;
        }
        navigate(navEl.dataset.nav);
        return;
      }

      const catCard = e.target.closest('[data-open-category]');
      if (catCard) {
        state.shopFilters.category = catCard.dataset.openCategory;
        navigate('shop');
        return;
      }

      const shopCatBtn = e.target.closest('[data-shop-cat]');
      if (shopCatBtn) {
        state.shopFilters.category = shopCatBtn.dataset.shopCat;
        loadShopProducts();
        return;
      }

      const addBtn = e.target.closest('[data-add-cart]');
      if (addBtn) {
        addToCart(Number(addBtn.dataset.addCart), 1);
        return;
      }

      const viewBtn = e.target.closest('[data-view-product]');
      if (viewBtn && !e.target.closest('[data-toggle-wish]')) {
        openProductModal(Number(viewBtn.dataset.viewProduct));
        return;
      }

      const wishBtn = e.target.closest('[data-toggle-wish]');
      if (wishBtn) {
        toggleWishlist(Number(wishBtn.dataset.toggleWish));
        return;
      }

      const copyBtn = e.target.closest('[data-copy-coupon]');
      if (copyBtn) {
        const code = copyBtn.dataset.copyCoupon;
        state.couponCode = code;
        localStorage.setItem('purchezo_coupon', code);
        try { await navigator.clipboard.writeText(code); } catch {}
        toast(`Promo code ${code} applied to your bag!`);
        refreshCartQuote();
        return;
      }

      const decBtn = e.target.closest('[data-cart-dec]');
      if (decBtn) {
        updateCartQty(Number(decBtn.dataset.cartDec), -1);
        return;
      }

      const incBtn = e.target.closest('[data-cart-inc]');
      if (incBtn) {
        updateCartQty(Number(incBtn.dataset.cartInc), 1);
        return;
      }

      const restockBtn = e.target.closest('[data-restock-id]');
      if (restockBtn) {
        try {
          await api(`/api/products/${restockBtn.dataset.restockId}`, {
            method: 'PUT',
            body: JSON.stringify({ stock: Number(restockBtn.dataset.restockVal) })
          });
          toast('Stock updated!');
          loadAdminStudio();
          loadHomeData();
        } catch (err) {
          toast(err.message, 'error');
        }
        return;
      }

      const delBtn = e.target.closest('[data-delete-prod]');
      if (delBtn) {
        try {
          await api(`/api/products/${delBtn.dataset.deleteProd}`, { method: 'DELETE' });
          toast('Product removed from catalog');
          loadAdminStudio();
          loadCategories();
          loadHomeData();
        } catch (err) {
          toast(err.message, 'error');
        }
        return;
      }

      const tabBtn = e.target.closest('[data-admin-tab]');
      if (tabBtn) {
        document.querySelectorAll('[data-admin-tab]').forEach((b) => b.classList.remove('active'));
        tabBtn.classList.add('active');
        const tab = tabBtn.dataset.adminTab;
        document.getElementById('adminTabOrders').hidden = tab !== 'orders';
        document.getElementById('adminTabInventory').hidden = tab !== 'inventory';
      }
    });

    // Delegated change for admin order status dropdown
    document.addEventListener('change', async (e) => {
      const sel = e.target.closest('[data-order-status]');
      if (sel) {
        try {
          await api(`/api/orders/${sel.dataset.orderStatus}/status`, {
            method: 'PATCH',
            body: JSON.stringify({ status: sel.value })
          });
          toast(`Order ${sel.dataset.orderStatus} → ${sel.value}`);
          loadAdminStudio();
        } catch (err) {
          toast(err.message, 'error');
        }
      }
    });

    // Header actions
    document.getElementById('headerSearchBtn').addEventListener('click', () => {
      navigate('shop');
      setTimeout(() => document.getElementById('shopSearchInput').focus(), 120);
    });

    document.getElementById('wishlistFilterBtn').addEventListener('click', () => {
      state.shopFilters.wishlistOnly = !state.shopFilters.wishlistOnly;
      document.getElementById('shopWishlistOnly').checked = state.shopFilters.wishlistOnly;
      navigate('shop');
    });

    document.getElementById('accountBtn').addEventListener('click', () => openAuthModal('login'));
    document.getElementById('cartTriggerBtn').addEventListener('click', openCartDrawer);
    document.getElementById('closeCartBtn').addEventListener('click', closeCartDrawer);
    document.getElementById('cartBackdrop').addEventListener('click', closeCartDrawer);
    document.getElementById('proceedCheckoutBtn').addEventListener('click', openCheckoutModal);

    document.getElementById('mobileMenuBtn').addEventListener('click', () => {
      const nav = document.getElementById('mobileNav');
      nav.hidden = !nav.hidden;
    });

    // Coupon apply
    document.getElementById('applyCouponBtn').addEventListener('click', () => {
      state.couponCode = document.getElementById('cartCouponInput').value.trim().toUpperCase();
      localStorage.setItem('purchezo_coupon', state.couponCode);
      refreshCartQuote();
    });

    // Shop filters
    let searchTimer = null;
    document.getElementById('shopSearchInput').addEventListener('input', (e) => {
      clearTimeout(searchTimer);
      searchTimer = setTimeout(() => {
        state.shopFilters.search = e.target.value;
        loadShopProducts();
      }, 220);
    });
    document.getElementById('shopPriceFilter').addEventListener('change', (e) => {
      state.shopFilters.price = e.target.value;
      loadShopProducts();
    });
    document.getElementById('shopSortSelect').addEventListener('change', (e) => {
      state.shopFilters.sort = e.target.value;
      loadShopProducts();
    });
    document.getElementById('shopInStockOnly').addEventListener('change', (e) => {
      state.shopFilters.inStock = e.target.checked;
      loadShopProducts();
    });
    document.getElementById('shopWishlistOnly').addEventListener('change', (e) => {
      state.shopFilters.wishlistOnly = e.target.checked;
      loadShopProducts();
    });

    // Order tracking form
    document.getElementById('trackOrderForm').addEventListener('submit', (e) => {
      e.preventDefault();
      lookupOrder(document.getElementById('trackOrderInput').value);
    });

    // Contact form
    document.getElementById('contactForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const res = await api('/api/contact', {
          method: 'POST',
          body: JSON.stringify({
            name: document.getElementById('contactName').value,
            email: document.getElementById('contactEmail').value,
            subject: document.getElementById('contactSubject').value,
            message: document.getElementById('contactMessage').value
          })
        });
        toast(`${res.message} (${res.ticketId})`);
        e.target.reset();
      } catch (err) {
        toast(err.message, 'error');
      }
    });

    // Admin actions
    document.getElementById('adminOpenLoginBtn').addEventListener('click', () => openAuthModal('login'));
    document.getElementById('adminQuickDemoBtn').addEventListener('click', async () => {
      try {
        const res = await api('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({ email: 'admin@purchezo.com', password: 'admin123' })
        });
        state.token = res.token;
        state.user = res.user;
        localStorage.setItem('purchezo_token', state.token);
        localStorage.setItem('purchezo_user', JSON.stringify(state.user));
        updateAccountUI();
        toast('Signed in as Purchezo Admin');
        loadAdminStudio();
      } catch (err) {
        toast(err.message, 'error');
      }
    });
    document.getElementById('refreshAdminBtn').addEventListener('click', loadAdminStudio);
    document.getElementById('openNewProductModalBtn').addEventListener('click', openNewProductModal);

    // Modal close buttons & backdrop clicks
    const modalPairs = [
      ['productModalBackdrop', 'closeProductModalBtn'],
      ['checkoutModalBackdrop', 'closeCheckoutModalBtn'],
      ['authModalBackdrop', 'closeAuthModalBtn'],
      ['adminProductBackdrop', 'closeAdminProductBtn']
    ];
    modalPairs.forEach(([backdropId, closeId]) => {
      const backdrop = document.getElementById(backdropId);
      document.getElementById(closeId).addEventListener('click', () => (backdrop.hidden = true));
      backdrop.addEventListener('click', (e) => {
        if (e.target === backdrop) backdrop.hidden = true;
      });
    });
  }

  document.addEventListener('DOMContentLoaded', init);
})();
