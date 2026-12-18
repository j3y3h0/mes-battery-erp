import { createBrowserRouter } from 'react-router'
import { RequireAuth } from '../components/auth/RequireAuth'
import { AppLayout } from '../components/layout/AppLayout'
import { AuditLogRoute, DashboardRoute, ItemListRoute, LoginRoute } from './lazyPages'

export const router = createBrowserRouter([
  { path: '/login', element: <LoginRoute /> },
  {
    path: '/',
    element: (
      <RequireAuth>
        <AppLayout />
      </RequireAuth>
    ),
    children: [
      { index: true, element: <DashboardRoute /> },
      { path: 'items', element: <ItemListRoute /> },
      { path: 'audit-logs', element: <AuditLogRoute /> },
    ],
  },
])
