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

export async function apiGet<T>(path: string, params?: Record<string, string | undefined>): Promise<T> {
  const query = new URLSearchParams()
  Object.entries(params ?? {}).forEach(([key, value]) => {
    if (value !== undefined && value !== '') query.set(key, value)
  })
  const url = query.size > 0 ? `${path}?${query}` : path

  const res = await fetch(url, { headers: { Accept: 'application/json' } })
  const body = (await res.json()) as ApiResponse<T>

  if (!res.ok || !body.success) {
    throw new ApiError(res.status, body.error?.code ?? 'UNKNOWN', body.error?.message ?? '요청에 실패했습니다.')
  }
  return body.data as T
}
