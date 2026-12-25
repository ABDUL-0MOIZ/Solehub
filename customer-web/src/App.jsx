import AdminPortal from './AdminPortal.jsx'
import StorefrontPage from './pages/StorefrontPage.jsx'

export default function App() {
  const isAdminRoute = window.location.pathname.startsWith('/admin')
  return isAdminRoute ? <AdminPortal /> : <StorefrontPage />
}
