import { NavLink, Outlet, useNavigate } from 'react-router'
import { clearSession, loadSession, type AppRole } from '../../api/session'

const menus: { to: string; label: string; roles: AppRole[] }[] = [
  { to: '/', label: '대시보드', roles: ['ADMIN', 'SALES', 'PLANNER', 'WAREHOUSE', 'INTEGRATION'] },
  { to: '/items', label: '품목 관리', roles: ['ADMIN', 'SALES', 'PLANNER', 'WAREHOUSE', 'INTEGRATION'] },
  { to: '/locations', label: '저장위치', roles: ['ADMIN', 'SALES', 'PLANNER', 'WAREHOUSE', 'INTEGRATION'] },
  { to: '/location-mappings', label: '위치 매핑', roles: ['ADMIN', 'SALES', 'PLANNER', 'WAREHOUSE', 'INTEGRATION'] },
  { to: '/grade-yields', label: '등급 비율', roles: ['ADMIN', 'SALES', 'PLANNER', 'WAREHOUSE', 'INTEGRATION'] },
  { to: '/partners', label: '거래처', roles: ['ADMIN', 'SALES', 'PLANNER', 'WAREHOUSE', 'INTEGRATION'] },
  { to: '/stocks', label: '현재고', roles: ['ADMIN', 'SALES', 'PLANNER', 'WAREHOUSE', 'INTEGRATION'] },
  { to: '/stock-transactions', label: '재고 원장', roles: ['ADMIN', 'SALES', 'PLANNER', 'WAREHOUSE', 'INTEGRATION'] },
  { to: '/sales-orders', label: '수주', roles: ['ADMIN', 'SALES'] },
  { to: '/shipment-orders', label: '출하지시', roles: ['ADMIN', 'SALES'] },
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
