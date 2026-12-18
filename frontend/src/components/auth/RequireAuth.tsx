import type { ReactNode } from 'react'
import { Navigate } from 'react-router'
import { loadSession } from '../../api/session'

export function RequireAuth({ children }: { children: ReactNode }) {
  if (!loadSession()) return <Navigate to="/login" replace />
  return children
}
