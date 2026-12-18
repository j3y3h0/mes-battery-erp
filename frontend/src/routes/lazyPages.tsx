import { lazy, Suspense, type ReactNode } from 'react'

const DashboardPage = lazy(() =>
  import('../features/dashboard/DashboardPage').then((module) => ({ default: module.DashboardPage })),
)
const ItemListPage = lazy(() =>
  import('../features/items/ItemListPage').then((module) => ({ default: module.ItemListPage })),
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
