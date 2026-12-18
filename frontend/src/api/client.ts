import { clearSession, loadSession, saveSession } from './session'
import type { ApiResponse } from './types'

export class ApiError extends Error {
  readonly code: string
  readonly status: number

  constructor(status: number, code: string, message: string) {
    super(message)
    this.status = status
    this.code = code
  }
}

interface RequestOptions {
  auth?: boolean
  retry?: boolean
}

let refreshing: Promise<boolean> | null = null

export async function apiGet<T>(path: string, params?: Record<string, string | undefined>): Promise<T> {
  const query = new URLSearchParams()
  Object.entries(params ?? {}).forEach(([key, value]) => {
    if (value !== undefined && value !== '') query.set(key, value)
  })
  const url = query.size > 0 ? `${path}?${query}` : path
  return apiSend<T>('GET', url)
}

export async function apiSend<T>(method: string, path: string, body?: unknown, options: RequestOptions = {}): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (options.auth !== false) {
    const session = loadSession()
    if (session) headers.Authorization = `Bearer ${session.accessToken}`
  }

  const res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  if (res.status === 401 && options.auth !== false && options.retry !== false && !path.startsWith('/api/auth/')) {
    const refreshed = await refreshSession()
    if (refreshed) return apiSend<T>(method, path, body, { ...options, retry: false })
    clearSession()
    window.location.assign('/login')
    throw new ApiError(401, 'A001', '인증이 필요합니다.')
  }

  const payload = (await res.json()) as ApiResponse<T>
  if (!res.ok || !payload.success) {
    throw new ApiError(res.status, payload.error?.code ?? 'UNKNOWN', payload.error?.message ?? '요청에 실패했습니다.')
  }
  return payload.data as T
}

async function refreshSession(): Promise<boolean> {
  const session = loadSession()
  if (!session) return false
  if (!refreshing) {
    refreshing = fetch('/api/auth/refresh', {
      method: 'POST',
      headers: { Accept: 'application/json', 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: session.refreshToken }),
    })
      .then(async (res) => {
        if (!res.ok) return false
        const body = (await res.json()) as ApiResponse<{ accessToken: string; refreshToken: string }>
        if (!body.success || !body.data) return false
        saveSession({ ...session, accessToken: body.data.accessToken, refreshToken: body.data.refreshToken })
        return true
      })
      .catch(() => false)
      .finally(() => {
        refreshing = null
      })
  }
  return refreshing
}
