import { useState } from 'react'
import AdminDashboard from './features/admin/AdminDashboard.jsx'
import { normalizeToken } from './services/api.js'
import './styles.css'

function readRole(token) {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(atob(payload)).role || ''
  } catch {
    return ''
  }
}

export default function AdminPortal() {
  const [token] = useState(() => normalizeToken(localStorage.getItem('solehub_token')))
  const role = readRole(token)
  const [toast, setToast] = useState(null)

  const showToast = (message, type = 'success') => {
    setToast({ message, type })
    window.clearTimeout(showToast.timer)
    showToast.timer = window.setTimeout(() => setToast(null), 3600)
  }

  if (!token || !['ADMIN', 'EMPLOYEE'].includes(role)) {
    return <main className='admin-access-denied'>
      <div className='admin-access-card'>
        <span className='eyebrow dark-eyebrow'>SOLEHUB WORKSPACE</span>
        <h1>Staff sign-in required.</h1>
        <p>Please sign in with an authorized staff account to open the administration portal.</p>
        <a className='button button-dark' href='/'>Return to storefront ↗</a>
      </div>
    </main>
  }

  return <div className='admin-application'>
    <header className='admin-topbar'>
      <a className='wordmark' href='/'>sole<span>hub</span><i>.</i></a>
      <div><span className='admin-topbar-label'>ADMINISTRATION</span><span className='role-chip admin'>{role}</span></div>
      <a className='admin-store-link' href='/'>View storefront ↗</a>
    </header>
    <AdminDashboard token={token} role={role} showToast={showToast} onSessionExpired={() => { localStorage.removeItem('solehub_token'); localStorage.removeItem('solehub_email'); window.location.assign('/') }} />
    {toast && <div className={'toast ' + toast.type} role='status'><span>{toast.type === 'error' ? '!' : '✳'}</span>{toast.message}<button onClick={() => setToast(null)} aria-label='Dismiss'>×</button></div>}
  </div>
}
