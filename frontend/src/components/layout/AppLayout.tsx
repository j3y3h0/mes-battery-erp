import { NavLink, Outlet, useNavigate } from 'react-router'
import { clearSession, loadSession, type AppRole } from '../../api/session'

const menus: { to: string; label: string; roles: AppRole[] }[] = [
  { to: '/', label: '대시보드', roles: ['ADMIN', 'SALES', 'PLANNER', 'WAREHOUSE', 'INTEGRATION'] },
  { to: '/items', label: '품목 관리', roles: ['ADMIN', 'SALES', 'PLANNER', 'WAREHOUSE', 'INTEGRATION'] },
  { to: '/audit-logs', label: '감사 로그', roles: ['ADMIN'] },
]

export function AppLayout() {
  const navigate = useNavigate()
  const session = loadSession()
  const visible = menus.filter((menu) => session && menu.roles.includes(session.role))

  const logout = () => {
    clearSession()
    navigate('/login')
  }

  return (
    <div className="layout">
      <aside className="sidebar">
        <h1 className="logo">Battery ERP</h1>
        <nav>
          {visible.map((menu) => (
            <NavLink key={menu.to} to={menu.to} end className="nav-link">
              {menu.label}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">
          {session && (
            <span className="who">
              {session.username} · {session.role}
            </span>
          )}
          <button type="button" className="linkish" onClick={logout}>
            로그아웃
          </button>
          {import.meta.env.VITE_USE_MOCK === 'true' && <span className="badge">MOCK MODE</span>}
        </div>
      </aside>
      <main className="content">
        <Outlet />
      </main>
    </div>
  )
}
