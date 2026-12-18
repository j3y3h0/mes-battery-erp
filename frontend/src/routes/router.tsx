import { createBrowserRouter } from 'react-router'
import { AppLayout } from '../components/layout/AppLayout'
import { DashboardRoute, ItemListRoute } from './lazyPages'

export const router = createBrowserRouter([
  {
    path: '/',
    element: <AppLayout />,
    children: [
      { index: true, element: <DashboardRoute /> },
      { path: 'items', element: <ItemListRoute /> },
    ],
  },
])
