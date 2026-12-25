import { useCallback, useEffect, useState } from 'react'

const API = import.meta.env.VITE_API_BASE_URL || ''
async function request(path, { token, ...options } = {}) {
  const cleanToken = String(token || '')
    .replace(/^Bearer\\s+/i, '')
    .replace(/^JWT Token:\\s*/i, '')
    .replace(/^["']|["']$/g, '')
    .trim()

  if (!cleanToken) {
    const error = new Error('Your admin session is missing. Please sign in again.')
    error.status = 401
    throw error
  }

  const headers = new Headers(options.headers || {})
  headers.set('Authorization', `Bearer ${cleanToken}`)
  if (options.body && !(options.body instanceof FormData)) headers.set('Content-Type', 'application/json')

  const response = await fetch(`${API}${path}`, { ...options, headers })
  const text = await response.text()
  let data = text
  try { data = text ? JSON.parse(text) : null } catch { /* keep plain text */ }

  if (!response.ok) {
    const serverMessage = typeof data === 'string' ? data : data?.detail || data?.message || data?.error
    const message = response.status === 401
      ? 'Your session has expired or the access token is no longer valid. Please sign in again.'
      : response.status === 403
        ? 'Your account does not have permission for this action. Ask an administrator to check your role.'
        : serverMessage || `Request failed (${response.status})`
    const error = new Error(String(message).replace(/^JWT Token:\\s*/i, ''))
    error.status = response.status
    throw error
  }

  return data
}

export default function AdminDashboard({ token, role, showToast, onSessionExpired }) {
  const [tab, setTab] = useState('catalog')
  const [loading, setLoading] = useState(true)
  const [products, setProducts] = useState([])
  const [categories, setCategories] = useState([])
  const [brands, setBrands] = useState([])
  const [users, setUsers] = useState([])
  const [variants, setVariants] = useState([])
  const [selectedProduct, setSelectedProduct] = useState('')
  const [selectedVariant, setSelectedVariant] = useState('')
  const [busy, setBusy] = useState(false)
  const [productForm, setProductForm] = useState({ name: '', description: '', price: '', brandId: '', categoryId: '', image: null })
  const [variantForm, setVariantForm] = useState({ sku: '', size: '', color: '', colorCode: '#6d7b55', price: '', active: true })
  const [categoryName, setCategoryName] = useState('')
  const [brandForm, setBrandForm] = useState({ name: '', image: null })
  const [stockForm, setStockForm] = useState({ warehouseCode: 'KHI-01', quantityOnHand: 20 })

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const [page, categoryRows, brandRows] = await Promise.all([
        request('/api/v1/products?page=0&size=50&sort=createdAt,desc', { token }),
        request('/api/v1/categories'),
        request('/api/v1/brands'),
      ])
      setProducts(page?.content || [])
      setCategories(categoryRows || [])
      setBrands(brandRows || [])
      if (role === 'ADMIN') setUsers(await request('/api/v1/admin/users', { token }))
    } catch (error) { if (error.status === 401) onSessionExpired?.(); showToast(error.message || 'Could not load staff data.', 'error') }
    finally { setLoading(false) }
  }, [onSessionExpired, role, showToast, token])

  useEffect(() => { load() }, [load])
  useEffect(() => {
    if (!selectedProduct) { setVariants([]); return }
    request(`/api/v1/products/${selectedProduct}/variants`, { token }).then(rows => setVariants(rows || [])).catch(error => showToast(error.message, 'error'))
  }, [selectedProduct, showToast, token])

  const run = async (action, success) => {
    setBusy(true)
    try { await action(); showToast(success); await load() }
    catch (error) { if (error.status === 401) onSessionExpired?.(); showToast(error.message || 'That change could not be saved.', 'error') }
    finally { setBusy(false) }
  }

  const createProduct = async event => {
    event.preventDefault()
    await run(async () => {
      const { image, ...fields } = productForm
      const created = await request('/api/v1/products', { token, method: 'POST', body: JSON.stringify({ ...fields, price: Number(productForm.price) }) })
      if (image) {
        const form = new FormData()
        form.append('image', image)
        form.append('altText', productForm.name)
        form.append('primary', 'true')
        form.append('sortOrder', '0')
        await request(`/api/v1/products/${created.id}/images`, { token, method: 'POST', body: form })
      }
      setSelectedProduct(created.id)
      setProductForm({ name: '', description: '', price: '', brandId: '', categoryId: '', image: null })
    }, 'Draft product created.')
  }

  const createVariant = async event => {
    event.preventDefault()
    await run(async () => {
      await request(`/api/v1/products/${selectedProduct}/variants`, { token, method: 'POST', body: JSON.stringify({ ...variantForm, price: Number(variantForm.price) }) })
      setVariantForm({ sku: '', size: '', color: '', colorCode: '#6d7b55', price: '', active: true })
      setVariants(await request(`/api/v1/products/${selectedProduct}/variants`, { token }))
    }, 'Size variant added.')
  }

  const createStock = async event => {
    event.preventDefault()
    const variant = variants.find(item => item.id === selectedVariant)
    const product = products.find(item => item.id === selectedProduct)
    if (!variant || !product) return showToast('Choose a product and a variant first.', 'error')
    await run(() => request('/api/v1/inventory/stock', { token, method: 'POST', body: JSON.stringify({ productId: product.id, variantId: variant.id, sku: variant.sku, warehouseCode: stockForm.warehouseCode, quantityOnHand: Number(stockForm.quantityOnHand) }) }), 'Stock added to the warehouse.')
  }

  const createBrand = async event => {
    event.preventDefault()
    if (!brandForm.image) return showToast('Choose a brand image to upload.', 'error')
    const formElement = event.currentTarget
    await run(async () => {
      const form = new FormData(); form.append('name', brandForm.name); form.append('image', brandForm.image)
      await request('/api/v1/brands', { token, method: 'POST', body: form })
      setBrandForm({ name: '', image: null })
      formElement.reset()
    }, 'Brand created.')
  }

  const createCategory = async event => {
    event.preventDefault()
    await run(async () => { await request('/api/v1/categories', { token, method: 'POST', body: JSON.stringify({ name: categoryName }) }); setCategoryName('') }, 'Category created.')
  }

  const setProductStatus = async product => {
    const next = product.status === 'ACTIVE' ? 'DRAFT' : 'ACTIVE'
    await run(() => request(`/api/v1/products/${product.id}/status`, { token, method: 'PATCH', body: JSON.stringify({ status: next }) }), `Product ${next.toLowerCase()}.`)
  }

  const changeRole = async (user, roleValue) => {
    if (user.role === roleValue) return
    await run(() => request(`/api/v1/admin/users/${user.id}/role`, { token, method: 'PATCH', body: JSON.stringify({ role: roleValue }) }), `Role updated for ${user.email}.`)
  }

  const staffTabs = [{ id: 'catalog', label: 'Catalog' }, { id: 'stock', label: 'Inventory' }, ...(role === 'ADMIN' ? [{ id: 'users', label: 'People' }] : [])]

  return <section className="staff-page">
    <div className="staff-hero"><div><span className="eyebrow dark-eyebrow">SOLEHUB WORKSPACE · {role}</span><h1>Make good<br /><em>things happen.</em></h1><p>Keep the catalog fresh, stock ready, and the right people in the right roles.</p></div><div className="staff-stat"><b>{String(products.length).padStart(2, '0')}</b><span>PRODUCTS<br />IN CATALOG</span></div></div>
    <div className="staff-layout"><aside className="staff-sidebar"><span>WORKSPACE</span>{staffTabs.map(item => <button key={item.id} className={tab === item.id ? 'staff-nav active' : 'staff-nav'} onClick={() => setTab(item.id)}>{item.label}<b>↗</b></button>)}<div className="staff-sidebar-note">Changes are saved directly to their owning service.</div></aside>
      <div className="staff-main">
        {loading ? <div className="staff-loading">Getting everything in place…</div> : tab === 'catalog' ? <>
          <div className="staff-section-title"><div><span className="eyebrow dark-eyebrow">THE LINEUP</span><h2>Catalog, with care.</h2></div><span>{products.length} ITEMS</span></div>
          <div className="staff-form-grid">
            <form className="staff-form" onSubmit={createProduct}><h3>Add a product</h3><label>Product name<input required maxLength="150" value={productForm.name} onChange={e => setProductForm({ ...productForm, name: e.target.value })} /></label><label>Short description<textarea required maxLength="5000" rows="2" value={productForm.description} onChange={e => setProductForm({ ...productForm, description: e.target.value })} /></label><div className="staff-two"><label>Base price (PKR)<input required type="number" min="1" step="0.01" value={productForm.price} onChange={e => setProductForm({ ...productForm, price: e.target.value })} /></label><label>Category<select required value={productForm.categoryId} onChange={e => setProductForm({ ...productForm, categoryId: e.target.value })}><option value="">Choose</option>{categories.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label></div><label>Brand<select required value={productForm.brandId} onChange={e => setProductForm({ ...productForm, brandId: e.target.value })}><option value="">Choose</option>{brands.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label><label>Product photo<input type="file" accept="image/*" onChange={e => setProductForm({ ...productForm, image: e.target.files?.[0] || null })} /><small>Optional now; upload a clean studio photo to make the shop feel complete.</small></label><button className="button button-dark button-wide" disabled={busy || !categories.length || !brands.length}>Save as draft <span>↗</span></button><small>Products start as draft. Add at least one size and stock before activating.</small></form>
            <form className="staff-form" onSubmit={createCategory}><h3>Make a category</h3><p className="staff-form-copy">Keep collections easy to browse.</p><label>Category name<input required value={categoryName} onChange={e => setCategoryName(e.target.value)} placeholder="Everyday runners" /></label><button className="button button-outline button-wide" disabled={busy}>Create category <span>↗</span></button><div className="staff-tags">{categories.map(item => <span key={item.id}>{item.name}</span>)}</div></form>
          </div>
          <form className="staff-form brand-form" onSubmit={createBrand}><div><h3>Bring a brand in</h3><p className="staff-form-copy">Logo image is stored by the product service media provider.</p></div><label>Brand name<input required value={brandForm.name} onChange={e => setBrandForm({ ...brandForm, name: e.target.value })} placeholder="Northline" /></label><label>Brand image<input required type="file" accept="image/*" onChange={e => setBrandForm({ ...brandForm, image: e.target.files?.[0] || null })} /></label><button className="button button-outline" disabled={busy}>Add brand <span>↗</span></button></form>
          <div className="staff-subsection"><div className="staff-section-title compact-title"><div><span className="eyebrow dark-eyebrow">PRODUCTS</span><h2>Ready when you are.</h2></div></div><div className="staff-table-wrap"><table className="staff-table"><thead><tr><th>PRODUCT</th><th>BRAND / CATEGORY</th><th>PRICE</th><th>STATUS</th><th>SHOP</th></tr></thead><tbody>{products.map(item => <tr key={item.id}><td><b>{item.name}</b><small>{item.slug}</small></td><td>{item.brandName}<small>{item.categoryName}</small></td><td>Rs. {Number(item.price).toLocaleString('en-PK')}</td><td><span className={`status-chip ${item.status.toLowerCase()}`}>{item.status}</span></td><td><button className="table-action" onClick={() => setProductStatus(item)}>{item.status === 'ACTIVE' ? 'Pause' : 'Activate'} ↗</button></td></tr>)}</tbody></table>{!products.length && <div className="staff-empty">Your catalog is a blank canvas. Create a category and brand to add a pair.</div>}</div></div>
        </> : tab === 'stock' ? <>
          <div className="staff-section-title"><div><span className="eyebrow dark-eyebrow">READY TO MOVE</span><h2>Stock the shelves.</h2></div></div>
          <div className="staff-stock-note">Each size and warehouse has its own stock record. Initial quantity is set once; later changes should use an adjustment with a reason.</div>
          <form className="staff-form stock-form" onSubmit={createStock}><h3>Add initial stock</h3><label>Product<select required value={selectedProduct} onChange={e => { setSelectedProduct(e.target.value); setSelectedVariant('') }}><option value="">Choose a product</option>{products.map(item => <option key={item.id} value={item.id}>{item.name} · {item.status}</option>)}</select></label><label>Size / variant<select required value={selectedVariant} onChange={e => setSelectedVariant(e.target.value)}><option value="">Choose a size</option>{variants.map(item => <option key={item.id} value={item.id}>{item.size} · {item.color} · {item.sku}</option>)}</select></label><div className="staff-two"><label>Warehouse code<input required value={stockForm.warehouseCode} onChange={e => setStockForm({ ...stockForm, warehouseCode: e.target.value.toUpperCase() })} /></label><label>Quantity on hand<input required min="0" type="number" value={stockForm.quantityOnHand} onChange={e => setStockForm({ ...stockForm, quantityOnHand: e.target.value })} /></label></div><button className="button button-dark" disabled={busy}>Add stock <span>↗</span></button></form>
          <div className="staff-tip"><b>Flow tip</b><span>Create a product → add a size variant → add its warehouse stock → activate the product. The storefront will then show it.</span></div>
        </> : <>
          <div className="staff-section-title"><div><span className="eyebrow dark-eyebrow">THE PEOPLE BEHIND THE PAIRS</span><h2>Access, thoughtfully.</h2></div><span>{users.length} ACCOUNTS</span></div>
          <p className="staff-form-copy">Public sign-up always creates a customer. Promote trusted people here; the Auth Service blocks self-demotion and removing the last admin.</p>
          <div className="staff-table-wrap"><table className="staff-table"><thead><tr><th>PERSON</th><th>EMAIL</th><th>ROLE</th><th>ACCESS</th></tr></thead><tbody>{users.map(user => <tr key={user.id}><td><b>{user.userName}</b><small>{user.id}</small></td><td>{user.email}</td><td><span className={`role-chip ${user.role.toLowerCase()}`}>{user.role}</span></td><td><select className="role-select" value={user.role} onChange={e => changeRole(user, e.target.value)} disabled={busy}><option>USER</option><option>EMPLOYEE</option><option>ADMIN</option></select></td></tr>)}</tbody></table>{!users.length && <div className="staff-empty">No accounts registered yet.</div>}</div>
        </>}
      </div>
    </div>
  </section>
}

