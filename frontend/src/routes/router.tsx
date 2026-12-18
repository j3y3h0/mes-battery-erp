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
  SalesOrderRoute,
  ShipmentOrderRoute,
  StockLedgerRoute,
  StockRoute,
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
      { path: 'stocks', element: <StockRoute /> },
      { path: 'stock-transactions', element: <StockLedgerRoute /> },
      { path: 'sales-orders', element: <SalesOrderRoute /> },
      { path: 'shipment-orders', element: <ShipmentOrderRoute /> },
      { path: 'audit-logs', element: <AuditLogRoute /> },
    ],
  },
])
