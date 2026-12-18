import { createBrowserRouter } from 'react-router'
import { RequireAuth } from '../components/auth/RequireAuth'
import { AppLayout } from '../components/layout/AppLayout'
import {
  AuditLogRoute,
  DashboardRoute,
  GradeYieldRoute,
  ItemListRoute,
  LocationRoute,
  LoginRoute,
  MappingRoute,
  PartnerRoute,
} from './lazyPages'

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
      { path: 'locations', element: <LocationRoute /> },
      { path: 'location-mappings', element: <MappingRoute /> },
      { path: 'grade-yields', element: <GradeYieldRoute /> },
      { path: 'partners', element: <PartnerRoute /> },
      { path: 'audit-logs', element: <AuditLogRoute /> },
    ],
  },
])
