import { NavLink, Outlet } from 'react-router'

const menus = [
  { to: '/', label: '대시보드' },
  { to: '/items', label: '품목 관리' },
]

export function AppLayout() {
  return (
    <div className="layout">
      <aside className="sidebar">
        <h1 className="logo">Battery ERP</h1>
        <nav>
          {menus.map((menu) => (
            <NavLink key={menu.to} to={menu.to} end className="nav-link">
              {menu.label}
            </NavLink>
          ))}
        </nav>
        {import.meta.env.VITE_USE_MOCK === 'true' && <span className="badge">MOCK MODE</span>}
      </aside>
      <main className="content">
        <Outlet />
      </main>
    </div>
  )
}
