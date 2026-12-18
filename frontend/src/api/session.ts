export type AppRole = 'ADMIN' | 'SALES' | 'PLANNER' | 'WAREHOUSE' | 'INTEGRATION'

export interface Session {
  username: string
  role: AppRole
  accessToken: string
  refreshToken: string
}

const KEY = 'erp.session'

export function loadSession(): Session | null {
  const raw = localStorage.getItem(KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as Session
  } catch {
    return null
  }
}

export function saveSession(session: Session) {
  localStorage.setItem(KEY, JSON.stringify(session))
}

export function clearSession() {
  localStorage.removeItem(KEY)
}
