import { useCallback, useEffect, useMemo, useState } from 'react'
import AdminDashboard from './AdminDashboard.jsx'

const API = import.meta.env.VITE_API_BASE_URL || ''
const WAREHOUSE = 'KHI-01'

function readJson(key, fallback) {
  try { return JSON.parse(localStorage.getItem(key)) ?? fallback } catch { return fallback }
}

async function api(path, { token, ...options } = {}) {
  const headers = new Headers(options.headers || {})
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (options.body && !(options.body instanceof FormData)) headers.set('Content-Type', 'application/json')
  const response = await fetch(`${API}${path}`, { ...options, headers })
  const text = await response.text()
  let data = text
  try { data = text ? JSON.parse(text) : null } catch { /* plain text response */ }
  if (!response.ok) {
    const message = typeof data === 'string' ? data : data?.detail || data?.message || data?.error || `Request failed (${response.status})`
    throw new Error(message.replace(/^JWT Token:\s*/i, ''))
  }
  return data
}

function Icon({ name, size = 20 }) {
  const common = { width: size, height: size, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', strokeWidth: 1.7, strokeLinecap: 'round', strokeLinejoin: 'round', 'aria-hidden': true }
  if (name === 'bag') return <svg {...common}><path d="M5 8h14l1 12H4L5 8Z"/><path d="M9 9V6a3 3 0 0 1 6 0v3"/></svg>
  if (name === 'search') return <svg {...common}><circle cx="10.8" cy="10.8" r="6.3"/><path d="m16 16 4.2 4.2"/></svg>
  if (name === 'user') return <svg {...common}><circle cx="12" cy="8" r="3.2"/><path d="M5.5 20a6.5 6.5 0 0 1 13 0"/></svg>
  if (name === 'arrow') return <svg {...common}><path d="M5 12h14M13 5l7 7-7 7"/></svg>
  if (name === 'close') return <svg {...common}><path d="m6 6 12 12M18 6 6 18"/></svg>
  if (name === 'plus') return <svg {...common}><path d="M12 5v14M5 12h14"/></svg>
  if (name === 'minus') return <svg {...common}><path d="M5 12h14"/></svg>
  return <svg {...common}><path d="M4 7h16M4 12h16M4 17h16"/></svg>
}

function money(value) {
  return new Intl.NumberFormat('en-PK', { style: 'currency', currency: 'PKR', maximumFractionDigits: 0 }).format(Number(value || 0))
}

function jwtClaim(token, name) {
  try {
    const part = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(atob(part))[name]
  } catch { return '' }
}

function ProductVisual({ product, image, index = 0, compact = false }) {
  return (
    <div className={`product-visual ${compact ? 'compact' : ''}`}>
      {image ? <img src={image.url} alt={image.altText || product.name} loading="lazy" /> : (
        <div className="image-placeholder" aria-label={`${product.name} image not uploaded`}><span>SH</span><small>PHOTO COMING SOON</small></div>
      )}
      {!compact && <span className="visual-index">0{(index % 9) + 1}</span>}
    </div>
  )
}

function AuthDialog({ onClose, onAuthenticated, showToast }) {
  const [mode, setMode] = useState('login')
  const [busy, setBusy] = useState(false)
  const [form, setForm] = useState({ userName: '', email: '', password: '' })

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    try {
      if (mode === 'register') {
        await api('/auth/register', { method: 'POST', body: JSON.stringify(form) })
        showToast('Account ready. Sign in to continue.')
        setMode('login')
      } else {
        const result = await api('/auth/login', { method: 'POST', body: JSON.stringify({ email: form.email, password: form.password }) })
        const token = String(result).replace(/^JWT Token:\s*/i, '').trim().replace(/^"|"$/g, '')
        if (!token || token.split('.').length !== 3) throw new Error('Login response did not include a valid session token.')
        localStorage.setItem('solehub_token', token)
        localStorage.setItem('solehub_email', form.email)
        onAuthenticated(token, form.email)
        showToast('You are signed in. Your bag is ready.')
        onClose()
      }
    } catch (error) { showToast(error.message, 'error') }
    finally { setBusy(false) }
  }

  return <div className="overlay" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
    <section className="auth-dialog" role="dialog" aria-modal="true" aria-labelledby="auth-title">
      <button className="icon-button dialog-close" onClick={onClose} aria-label="Close"><Icon name="close" /></button>
      <div className="dialog-kicker">GOOD TO SEE YOU</div>
      <h2 id="auth-title">{mode === 'login' ? 'Your SoleHub, your way.' : 'Join the good walk.'}</h2>
      <p className="dialog-copy">{mode === 'login' ? 'Sign in to pick up where you left off.' : 'Create an account and find a pair made for your every day.'}</p>
      <form onSubmit={submit} className="auth-form">
        {mode === 'register' && <label>Your name<input required autoComplete="name" value={form.userName} onChange={e => setForm({ ...form, userName: e.target.value })} placeholder="Ayesha Khan" /></label>}
        <label>Email address<input required type="email" autoComplete="email" value={form.email} onChange={e => setForm({ ...form, email: e.target.value })} placeholder="you@example.com" /></label>
        <label>Password<input required minLength="8" type="password" autoComplete={mode === 'login' ? 'current-password' : 'new-password'} value={form.password} onChange={e => setForm({ ...form, password: e.target.value })} placeholder="At least 8 characters" /></label>
        <button className="button button-dark button-wide" disabled={busy}>{busy ? 'One moment…' : mode === 'login' ? 'Sign in' : 'Create account'} <Icon name="arrow" /></button>
      </form>
      <div className="auth-switch">{mode === 'login' ? 'New around here?' : 'Already have an account?'} <button onClick={() => setMode(mode === 'login' ? 'register' : 'login')}>{mode === 'login' ? 'Create an account' : 'Sign in'}</button></div>
    </section>
  </div>
}

function App() {
  const [token, setToken] = useState(() => {
    const stored = localStorage.getItem('solehub_token') || ''
    const clean = stored.replace(/^Bearer\\s+/i, '').replace(/^JWT Token:\\s*/i, '').replace(/^["']|["']$/g, '').trim()
    if (clean !== stored) localStorage.setItem('solehub_token', clean)
    return clean
  })
  const [email, setEmail] = useState(() => localStorage.getItem('solehub_email') || '')
  const role = jwtClaim(token, 'role')
  const [products, setProducts] = useState([])
  const [categories, setCategories] = useState([])
  const [cart, setCart] = useState(() => readJson('solehub_cart', []))
  const [search, setSearch] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [busy, setBusy] = useState(true)
  const [authOpen, setAuthOpen] = useState(false)
  const [cartOpen, setCartOpen] = useState(false)
  const [accountOpen, setAccountOpen] = useState(false)
  const [activeTab, setActiveTab] = useState('shop')
  const [orders, setOrders] = useState([])
  const [payments, setPayments] = useState([])
  const [toast, setToast] = useState(null)
  const [checkout, setCheckout] = useState(() => readJson('solehub_checkout', null))
  const [paymentToken, setPaymentToken] = useState('demo_approved')
  const [checkoutBusy, setCheckoutBusy] = useState(false)

  const showToast = useCallback((message, type = 'success') => {
    setToast({ message, type })
    window.clearTimeout(showToast.timer)
    showToast.timer = window.setTimeout(() => setToast(null), 3600)
  }, [])

  const loadCatalog = useCallback(async () => {
    setBusy(true)
    try {
      const params = new URLSearchParams({ status: 'ACTIVE', page: '0', size: '24', sort: 'createdAt,desc' })
      if (search.trim()) params.set('query', search.trim())
      if (categoryId) params.set('categoryId', categoryId)
      const [page, categoryList] = await Promise.all([
        api(`/api/v1/products?${params}`),
        api('/api/v1/categories'),
      ])
      const rows = page?.content || []
      const enhanced = await Promise.all(rows.map(async product => {
        const [variants, images] = await Promise.all([
          api(`/api/v1/products/${product.id}/variants`).catch(() => []),
          api(`/api/v1/products/${product.id}/images`).catch(() => []),
        ])
        return { ...product, variants: variants.filter(item => item.active), images }
      }))
      setProducts(enhanced)
      setCategories(categoryList || [])
    } catch (error) {
      setProducts([])
      showToast(error.message || 'Could not load the catalog.', 'error')
    } finally { setBusy(false) }
  }, [categoryId, search, showToast])

  useEffect(() => { const timer = setTimeout(loadCatalog, 220); return () => clearTimeout(timer) }, [loadCatalog])
  useEffect(() => { localStorage.setItem('solehub_cart', JSON.stringify(cart)) }, [cart])
  useEffect(() => { checkout ? localStorage.setItem('solehub_checkout', JSON.stringify(checkout)) : localStorage.removeItem('solehub_checkout') }, [checkout])

  const loadAccountData = useCallback(async () => {
    if (!token) return
    try {
      const [orderPage, paymentList] = await Promise.all([
        api('/api/v1/orders/me?page=0&size=20&sort=createdAt,desc', { token }),
        api('/api/v1/payments/me', { token }),
      ])
      setOrders(orderPage?.content || [])
      setPayments(paymentList || [])
    } catch (error) { showToast(error.message, 'error') }
  }, [token, showToast])

  useEffect(() => { if (activeTab === 'account') loadAccountData() }, [activeTab, loadAccountData])

  const cartCount = cart.reduce((total, item) => total + item.quantity, 0)
  const subtotal = cart.reduce((total, item) => total + Number(item.variant.price) * item.quantity, 0)
  const updateCart = (product, variant, delta) => {
    setCart(current => {
      const key = `${product.id}:${variant.id}`
      const found = current.find(item => item.key === key)
      if (!found && delta > 0) return [...current, { key, product, variant, quantity: 1 }]
      return current.map(item => item.key === key ? { ...item, quantity: Math.max(0, Math.min(10, item.quantity + delta)) } : item).filter(item => item.quantity > 0)
    })
    setCheckout(null)
  }

  const signOut = () => {
    localStorage.removeItem('solehub_token'); localStorage.removeItem('solehub_email')
    setToken(''); setEmail(''); setAccountOpen(false); setActiveTab('shop')
    setOrders([]); setPayments([]); showToast('Signed out safely.')
  }

  const beginCheckout = async () => {
    if (!token) { setCartOpen(false); setAuthOpen(true); showToast('Sign in to continue to checkout.'); return }
    if (!cart.length) return
    setCheckoutBusy(true)
    try {
      let activeCheckout = checkout
      if (!activeCheckout || !activeCheckout.orderId) {
        activeCheckout = activeCheckout || { orderKey: `order-${crypto.randomUUID()}`, paymentKey: `payment-${crypto.randomUUID()}` }
        setCheckout(activeCheckout)
        const order = await api('/api/v1/orders', {
          method: 'POST', token, headers: { 'Idempotency-Key': activeCheckout.orderKey },
          body: JSON.stringify({ items: cart.map(item => ({ productId: item.product.id, variantId: item.variant.id, warehouseCode: WAREHOUSE, quantity: item.quantity })) }),
        })
        activeCheckout = { ...activeCheckout, orderId: order.id, status: order.status }
        setCheckout(activeCheckout)
      }
      showToast(`Order reserved · ${activeCheckout.orderId.slice(0, 8).toUpperCase()}`)
    } catch (error) { showToast(error.message || 'Could not reserve this order.', 'error') }
    finally { setCheckoutBusy(false) }
  }

  const payNow = async () => {
    if (!token || !checkout?.orderId) return
    setCheckoutBusy(true)
    try {
      const result = await api('/api/v1/payments', {
        method: 'POST', token, headers: { 'Idempotency-Key': checkout.paymentKey },
        body: JSON.stringify({ orderId: checkout.orderId, paymentMethodToken: paymentToken }),
      })
      if (result.status === 'SUCCEEDED') {
        showToast('Payment approved. Your pair is on its way.')
        setCart([]); setCheckout(null); setCartOpen(false); setActiveTab('account')
        await loadAccountData()
      } else {
        showToast('Demo payment was declined. Try again with approval selected.', 'error')
        setCheckout({ ...checkout, paymentKey: `payment-${crypto.randomUUID()}` })
      }
    } catch (error) {
      showToast(error.message || 'Payment could not be completed. Retry to resume safely.', 'error')
    } finally { setCheckoutBusy(false) }
  }

  const filteredProducts = useMemo(() => products, [products])

  return <div className="site-shell">
    <div className="announcement"><span>MADE FOR THE MILES AHEAD</span><span className="announcement-right">Complimentary delivery on orders over Rs. 8,000</span></div>
    <header className="site-header">
      <button className="mobile-menu icon-button" aria-label="Go to collection" onClick={() => { setActiveTab('shop'); document.getElementById('collection')?.scrollIntoView({ behavior: 'smooth' }) }}><Icon name="menu" /></button>
      <a className="wordmark" href="#top" onClick={() => setActiveTab('shop')}>sole<span>hub</span><i>.</i></a>
      <nav className="main-nav" aria-label="Main navigation">
        <button className={activeTab === 'shop' ? 'nav-link active' : 'nav-link'} onClick={() => setActiveTab('shop')}>Shop all</button>
        <button className="nav-link" onClick={() => { setActiveTab('shop'); setCategoryId('') }}>New arrivals <span className="new-dot" /></button>
        <button className="nav-link" onClick={() => document.querySelector('.promise-section')?.scrollIntoView({ behavior: 'smooth' })}>Our story</button>
        {['ADMIN', 'EMPLOYEE'].includes(role) && <button className={activeTab === 'staff' ? 'nav-link active' : 'nav-link'} onClick={() => setActiveTab('staff')}>Staff studio</button>}
      </nav>
      <div className="header-actions">
        <label className="search-box"><Icon name="search" /><input aria-label="Search sneakers" placeholder="Find your pair" value={search} onChange={e => { setSearch(e.target.value); setActiveTab('shop') }} /></label>
        <div className="account-wrap">
          <button className="icon-button account-button" aria-label={token ? 'Account menu' : 'Sign in'} onClick={() => token ? setAccountOpen(!accountOpen) : setAuthOpen(true)}><Icon name="user" /></button>
          {accountOpen && <div className="account-popover"><span className="account-email">{email}</span><button onClick={() => { setActiveTab('account'); setAccountOpen(false) }}>Orders & account</button><button onClick={signOut}>Sign out</button></div>}
        </div>
        <button className="bag-button" onClick={() => setCartOpen(true)} aria-label={`Shopping bag, ${cartCount} items`}><Icon name="bag" /><span>Bag</span><b>{cartCount}</b></button>
      </div>
    </header>

    <main id="top">
      {activeTab === 'shop' ? <>
        <section className="hero">
          <div className="hero-copy">
            <span className="eyebrow"><i /> SOLEHUB · THE EVERYDAY EDIT</span>
            <h1>Good shoes.<br /><em>Good days.</em></h1>
            <p>Well-made sneakers for the long way round, the quick coffee, and everything in between.</p>
            <button className="button button-lime" onClick={() => document.getElementById('collection')?.scrollIntoView({ behavior: 'smooth' })}>Shop the collection <Icon name="arrow" /></button>
            <div className="hero-footnote"><span>DESIGNED FOR DAILY MILES</span><span className="hero-line" /><span>Comfort, considered.</span></div>
          </div>
          <div className="hero-art">
            <img src="https://images.unsplash.com/photo-1700407592504-f4de855d559a?auto=format&fit=crop&fm=jpg&q=85&w=1800" alt="An everyday sneaker photographed in a neutral studio" fetchPriority="high" />
            <div className="hero-photo-label"><span>THE EVERYDAY EDIT</span><b>01 / 06</b></div>
            <a className="hero-photo-credit" href="https://unsplash.com/photos/a-side-profile-of-a-stylish-sneaker-on-a-dark-background-p5C9ZTeDzko" target="_blank" rel="noreferrer">PHOTO: FUJIPHILM / UNSPLASH</a>
          </div>
          <div className="hero-bottom-note"><span>GOOD DESIGN, BETTER DAYS.</span><span>SCROLL TO FIND YOURS ↓</span></div>
        </section>

        <section className="ticker" aria-label="SoleHub values"><div className="ticker-track">{Array.from({ length: 4 }).map((_, i) => <span key={i}>COMFORT THAT GOES PLACES <b>✳</b> MADE TO MOVE, MADE TO LAST <b>✳</b> GOOD DESIGN, NO DRAMA <b>✳</b></span>)}</div></section>

        <section id="collection" className="collection-section">
          <div className="section-heading">
            <div><span className="eyebrow dark-eyebrow">THE LINEUP</span><h2>A little less ordinary.</h2><p>Pairs that feel like you, on your best day.</p></div>
            <div className="collection-count"><b>{busy ? '—' : String(filteredProducts.length).padStart(2, '0')}</b><span>PAIRS<br />TO LOVE</span></div>
          </div>
          <div className="collection-tools">
            <div className="category-pills"><button className={!categoryId ? 'pill selected' : 'pill'} onClick={() => setCategoryId('')}>Everything</button>{categories.map(category => <button key={category.id} className={categoryId === category.id ? 'pill selected' : 'pill'} onClick={() => setCategoryId(category.id)}>{category.name}</button>)}</div>
            <span className="sort-label">SORT BY <b>Just landed ↕</b></span>
          </div>
          {busy ? <div className="product-grid">{[0, 1, 2, 3].map(i => <div className="product-skeleton" key={i}><div /><span /><i /></div>)}</div> : filteredProducts.length ? <div className="product-grid">
            {filteredProducts.map((product, index) => <ProductCard key={product.id} product={product} index={index} onAdd={updateCart} showToast={showToast} />)}
          </div> : <div className="empty-catalog"><div className="empty-mark">SH / 01</div><h3>The first drop is on its way.</h3><p>We’re getting the SoleHub collection ready. Check back soon for your next everyday pair.</p>{(search || categoryId) && <button className="button button-dark" onClick={() => { setSearch(''); setCategoryId('') }}>Clear filters <Icon name="arrow" /></button>}</div>}
          <div className="catalog-note"><span>MADE TO MOVE WITH YOU.</span><span>NEW PAIRS ARRIVE OFTEN <b>✳</b></span></div>
        </section>

        <section className="promise-section"><div className="promise-title"><span className="eyebrow dark-eyebrow">THE SOLEHUB PROMISE</span><h2>Good from<br />the <em>ground up.</em></h2></div><div className="promise-grid"><article><span>01</span><h3>All-day, all ways.</h3><p>Comfort built into every step, from the first coffee to the last call.</p></article><article><span>02</span><h3>Thoughtfully made.</h3><p>Considered materials, careful details, and fewer things done better.</p></article><article><span>03</span><h3>Here when you need us.</h3><p>Real people, easy returns, and a little help finding the right fit.</p></article></div></section>
      </> : activeTab === 'account' ? <AccountPage email={email} orders={orders} payments={payments} busy={!token} onShop={() => setActiveTab('shop')} /> : <AdminDashboard token={token} role={role} showToast={showToast} onSessionExpired={() => {
        localStorage.removeItem('solehub_token')
        localStorage.removeItem('solehub_email')
        setToken('')
        setEmail('')
        setActiveTab('shop')
        setAuthOpen(true)
      }} />}
    </main>

    <footer className="site-footer"><div className="footer-top"><a className="wordmark footer-wordmark" href="#top">sole<span>hub</span><i>.</i></a><p>A better everyday starts at your feet.</p><button className="footer-shop" onClick={() => { setActiveTab('shop'); window.scrollTo({ top: 0, behavior: 'smooth' }) }}>Back to the shop <Icon name="arrow" /></button></div><div className="footer-bottom"><span>© 2026 SOLEHUB. TAKE THE LONG WAY HOME.</span><span>MADE FOR EVERYWHERE.</span></div></footer>

    {cartOpen && <div className="drawer-layer" onMouseDown={e => e.target === e.currentTarget && setCartOpen(false)}><aside className="cart-drawer" aria-label="Shopping bag">
      <div className="drawer-head"><div><span className="eyebrow dark-eyebrow">YOUR PICKS</span><h2>The good stuff. <span>({cartCount})</span></h2></div><button className="icon-button" onClick={() => setCartOpen(false)} aria-label="Close bag"><Icon name="close" /></button></div>
      {!checkout?.orderId ? <>
        <div className="cart-items">{cart.length ? cart.map((item, index) => <div className="cart-item" key={item.key}><ProductVisual product={item.product} image={item.product.images?.find(i => i.primary) || item.product.images?.[0]} index={index} compact /><div className="cart-item-details"><b>{item.product.name}</b><span>{item.variant.color} · {item.variant.size}</span><strong>{money(item.variant.price)}</strong><div className="quantity"><button onClick={() => updateCart(item.product, item.variant, -1)} aria-label="Decrease quantity"><Icon name="minus" size={15} /></button><span>{item.quantity}</span><button onClick={() => updateCart(item.product, item.variant, 1)} aria-label="Increase quantity"><Icon name="plus" size={15} /></button></div></div><button className="remove-item" onClick={() => updateCart(item.product, item.variant, -item.quantity)}>Remove</button></div>) : <div className="empty-bag"><span>✳</span><h3>Your bag is taking a breather.</h3><p>Find a pair that makes the long way home feel short.</p><button className="button button-dark" onClick={() => setCartOpen(false)}>Keep looking <Icon name="arrow" /></button></div>}</div>
        {cart.length > 0 && <div className="cart-summary"><div className="subtotal"><span>Subtotal</span><b>{money(subtotal)}</b></div><p>Delivery and any applicable taxes calculated at checkout.</p><button className="button button-dark button-wide" disabled={checkoutBusy} onClick={beginCheckout}>{checkoutBusy ? 'Reserving your pair…' : token ? 'Continue to checkout' : 'Sign in to checkout'} <Icon name="arrow" /></button><div className="secure-note">✳ YOUR ORDER IS RESERVED BEFORE PAYMENT</div></div>}
      </> : <div className="payment-panel"><div className="checkout-step">STEP 02 / 02 <span>PAYMENT</span></div><h3>One last little thing.</h3><p className="payment-disclaimer">This learning project uses a demo payment simulator. No card information is collected and no real money is charged.</p><div className="order-recap"><span>Order reserved</span><b>#{checkout.orderId.slice(0, 8).toUpperCase()}</b><small>Your stock is held for a limited time.</small></div><label className="demo-select-label">DEMO PAYMENT RESULT<select value={paymentToken} onChange={e => setPaymentToken(e.target.value)}><option value="demo_approved">Approve payment — test success</option><option value="demo_declined">Decline payment — test failure</option></select></label><button className="button button-lime button-wide" disabled={checkoutBusy} onClick={payNow}>{checkoutBusy ? 'Finishing checkout…' : `Pay ${money(subtotal)} (demo)`} <Icon name="arrow" /></button><button className="text-button cancel-checkout" disabled={checkoutBusy} onClick={async () => {try {await api(`/api/v1/orders/${checkout.orderId}/cancel`, {method:'POST', token});setCheckout(null);showToast('Order cancelled and stock released.')}catch(error){showToast(error.message,'error')}}}>Cancel order and release stock</button></div>}
    </aside></div>}

    {authOpen && <AuthDialog onClose={() => setAuthOpen(false)} onAuthenticated={(newToken, newEmail) => { setToken(newToken); setEmail(newEmail) }} showToast={showToast} />}
    {toast && <div className={`toast ${toast.type}`} role="status"><span>{toast.type === 'error' ? '!' : '✳'}</span>{toast.message}<button onClick={() => setToast(null)} aria-label="Dismiss"><Icon name="close" size={16} /></button></div>}
  </div>
}

function ProductCard({ product, index, onAdd, showToast }) {
  const [variantId, setVariantId] = useState(product.variants[0]?.id || '')
  const [adding, setAdding] = useState(false)
  const variant = product.variants.find(item => item.id === variantId)
  const image = product.images?.find(item => item.primary) || product.images?.[0]
  const add = () => {
    if (!variant) { showToast('This pair has no active sizes available yet.', 'error'); return }
    onAdd(product, variant, 1)
    setAdding(true); setTimeout(() => setAdding(false), 850)
    showToast(`${product.name} added to your bag.`)
  }
  return <article className="product-card">
    <div className="product-media"><ProductVisual product={product} image={image} index={index} /><span className="product-badge">{index < 3 ? 'THE DAILY' : 'GOOD PICK'}</span><button className="quick-add" onClick={add} aria-label={`Add ${product.name} to bag`}>{adding ? '✓' : <Icon name="plus" size={18} />}</button></div>
    <div className="product-info"><div className="product-meta"><span>{product.brandName || 'SOLEHUB ORIGINALS'}</span><span>{product.categoryName || 'EVERYDAY'}</span></div><h3>{product.name}</h3><p className="product-description">{product.description}</p><div className="product-buy-row"><div><b>{money(variant?.price || product.price)}</b><span>PKR · all taxes included</span></div><label className="size-select"><span>SIZE</span><select value={variantId} onChange={e => setVariantId(e.target.value)} aria-label={`Choose size for ${product.name}`} disabled={!product.variants.length}><option value="" disabled>—</option>{product.variants.map(option => <option key={option.id} value={option.id}>{option.size}</option>)}</select></label></div><button className="add-line" onClick={add} disabled={!variant}>Add to bag <Icon name="arrow" /></button></div>
  </article>
}

function AccountPage({ email, orders, payments, busy, onShop }) {
  const [view, setView] = useState('orders')
  if (busy) return <section className="account-page signed-out"><span className="eyebrow dark-eyebrow">YOUR SOLEHUB</span><h1>The good stuff,<br /><em>all in one place.</em></h1><p>Sign in to see your orders and payment updates.</p><button className="button button-dark" onClick={onShop}>Back to shop <Icon name="arrow" /></button></section>
  return <section className="account-page"><div className="account-hero"><span className="eyebrow dark-eyebrow">YOUR SOLEHUB</span><h1>Hey there,<br /><em>{email.split('@')[0]}.</em></h1><p>Every good step starts somewhere.</p></div><div className="account-content"><div className="account-tabs"><button className={view === 'orders' ? 'account-tab selected' : 'account-tab'} onClick={() => setView('orders')}>Orders <b>{orders.length}</b></button><button className={view === 'payments' ? 'account-tab selected' : 'account-tab'} onClick={() => setView('payments')}>Payments <b>{payments.length}</b></button></div>{view === 'orders' ? orders.length ? <div className="history-list">{orders.map(order => <article className="history-card" key={order.id}><div className="history-number"><span>ORDER</span><b>#{order.id.slice(0, 8).toUpperCase()}</b></div><div className="history-pairs">{order.items?.map(item => <span key={`${item.variantId}-${item.warehouseCode}`}>{item.quantity} × {item.sku} · {item.size}</span>)}</div><div className={`status-chip ${String(order.status).toLowerCase()}`}>{String(order.status).replaceAll('_', ' ')}</div><strong>{money(order.totalAmount)}</strong><time>{new Date(order.createdAt).toLocaleDateString()}</time></article>)}</div> : <div className="history-empty"><span>✳</span><h3>Nothing on the way. Yet.</h3><p>Your next everyday pair is waiting to be found.</p><button className="button button-dark" onClick={onShop}>Find your pair <Icon name="arrow" /></button></div> : payments.length ? <div className="history-list">{payments.map(payment => <article className="history-card" key={payment.id}><div className="history-number"><span>PAYMENT</span><b>#{payment.id.slice(0, 8).toUpperCase()}</b></div><div className="history-pairs"><span>Order #{payment.orderId.slice(0, 8).toUpperCase()}</span></div><div className={`status-chip ${String(payment.status).toLowerCase()}`}>{payment.status}</div><strong>{money(payment.amount)}</strong><time>{new Date(payment.createdAt).toLocaleDateString()}</time></article>)}</div> : <div className="history-empty"><span>✳</span><h3>No payments just yet.</h3><p>Payment updates will show here when you check out.</p></div>}</div></section>
}

export default App
