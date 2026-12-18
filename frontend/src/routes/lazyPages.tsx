import { lazy, Suspense, type ReactNode } from 'react'

const DashboardPage = lazy(() =>
  import('../features/dashboard/DashboardPage').then((module) => ({ default: module.DashboardPage })),
)
const ItemListPage = lazy(() =>
  import('../features/items/ItemListPage').then((module) => ({ default: module.ItemListPage })),
)
const AuditLogPage = lazy(() =>
  import('../features/audit/AuditLogPage').then((module) => ({ default: module.AuditLogPage })),
)
const LoginPage = lazy(() => import('../features/auth/LoginPage').then((module) => ({ default: module.LoginPage })))
const LocationPage = lazy(() => import('../features/master/masterPages').then((module) => ({ default: module.LocationPage })))
const MappingPage = lazy(() => import('../features/master/masterPages').then((module) => ({ default: module.MappingPage })))
const GradeYieldPage = lazy(() =>
  import('../features/master/masterPages').then((module) => ({ default: module.GradeYieldPage })),
)
const PartnerPage = lazy(() => import('../features/master/masterPages').then((module) => ({ default: module.PartnerPage })))
const StockPage = lazy(() => import('../features/inventory/StockPage').then((module) => ({ default: module.StockPage })))
const StockLedgerPage = lazy(() =>
  import('../features/inventory/StockLedgerPage').then((module) => ({ default: module.StockLedgerPage })),
)
const SalesOrderPage = lazy(() =>
  import('../features/sales/SalesOrderPage').then((module) => ({ default: module.SalesOrderPage })),
)
const ShipmentOrderPage = lazy(() =>
  import('../features/sales/ShipmentOrderPage').then((module) => ({ default: module.ShipmentOrderPage })),
)

function LazyPage({ children }: { children: ReactNode }) {
  return <Suspense fallback={<p>불러오는 중...</p>}>{children}</Suspense>
}

export function DashboardRoute() {
  return (
    <LazyPage>
      <DashboardPage />
    </LazyPage>
  )
}

export function ItemListRoute() {
  return (
    <LazyPage>
      <ItemListPage />
    </LazyPage>
  )
}

export function AuditLogRoute() {
  return (
    <LazyPage>
      <AuditLogPage />
    </LazyPage>
  )
}

export function LocationRoute() {
  return (
    <LazyPage>
      <LocationPage />
    </LazyPage>
  )
}

export function MappingRoute() {
  return (
    <LazyPage>
      <MappingPage />
    </LazyPage>
  )
}

export function GradeYieldRoute() {
  return (
    <LazyPage>
      <GradeYieldPage />
    </LazyPage>
  )
}

export function PartnerRoute() {
  return (
    <LazyPage>
      <PartnerPage />
    </LazyPage>
  )
}

export function StockRoute() {
  return (
    <LazyPage>
      <StockPage />
    </LazyPage>
  )
}

export function StockLedgerRoute() {
  return (
    <LazyPage>
      <StockLedgerPage />
    </LazyPage>
  )
}

export function SalesOrderRoute() {
  return (
    <LazyPage>
      <SalesOrderPage />
    </LazyPage>
  )
}

export function ShipmentOrderRoute() {
  return (
    <LazyPage>
      <ShipmentOrderPage />
    </LazyPage>
  )
}

export function LoginRoute() {
  return (
    <LazyPage>
      <LoginPage />
    </LazyPage>
  )
}
