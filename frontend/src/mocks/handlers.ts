import { http, HttpResponse } from 'msw'
import type { AppRole } from '../api/session'
import { items } from './data/items'

const accounts: Record<string, { password: string; role: AppRole }> = {
  admin: { password: 'admin123', role: 'ADMIN' },
  sales: { password: 'sales123', role: 'SALES' },
  planner: { password: 'planner123', role: 'PLANNER' },
  warehouse: { password: 'warehouse123', role: 'WAREHOUSE' },
  integration: { password: 'integration123', role: 'INTEGRATION' },
}

function tokens(username: string, role: AppRole) {
  return {
    accessToken: `mock.${role}.access.${username}`,
    refreshToken: `mock.${role}.refresh.${username}`,
    username,
    role,
  }
}

export const handlers = [
  http.post('/api/auth/login', async ({ request }) => {
    const body = (await request.json()) as { username?: string; password?: string }
    const account = body.username ? accounts[body.username] : undefined
    if (!account || account.password !== body.password) {
      return HttpResponse.json(
        { success: false, data: null, error: { code: 'A003', message: '아이디 또는 비밀번호가 올바르지 않습니다.' } },
        { status: 401 },
      )
    }
    return HttpResponse.json({ success: true, data: tokens(body.username ?? '', account.role), error: null })
  }),

  http.post('/api/auth/refresh', async ({ request }) => {
    const body = (await request.json()) as { refreshToken?: string }
    const parts = body.refreshToken?.split('.') ?? []
    const role = parts[1] as AppRole | undefined
    const username = parts[3]
    if (!role || !username || !accounts[username]) {
      return HttpResponse.json(
        { success: false, data: null, error: { code: 'A001', message: '인증이 필요합니다.' } },
        { status: 401 },
      )
    }
    return HttpResponse.json({ success: true, data: tokens(username, role), error: null })
  }),

  http.get('/api/audit-logs', () => {
    return HttpResponse.json({
      success: true,
      data: { content: [], page: 0, size: 50, totalElements: 0, totalPages: 0 },
      error: null,
    })
  }),

  http.get('/api/items', ({ request }) => {
    const url = new URL(request.url)
    const itemType = url.searchParams.get('itemType')
    const page = Number(url.searchParams.get('page') ?? '0')
    const size = Number(url.searchParams.get('size') ?? '50')
    const sort = url.searchParams.get('sort') ?? 'code,asc'
    const [field, direction] = sort.split(',')
    const filtered = itemType ? items.filter((item) => item.itemType === itemType) : [...items]
    filtered.sort((left, right) => {
      const a = String(left[field as keyof typeof left] ?? '')
      const b = String(right[field as keyof typeof right] ?? '')
      return direction === 'desc' ? b.localeCompare(a) : a.localeCompare(b)
    })
    const content = filtered.slice(page * size, page * size + size)
    const totalElements = filtered.length
    const totalPages = Math.max(1, Math.ceil(totalElements / size))
    return HttpResponse.json({
      success: true,
      data: { content, page, size, totalElements, totalPages },
      error: null,
    })
  }),

  http.get('/api/items/:code', ({ params }) => {
    const item = items.find((i) => i.code === params.code)
    if (!item) {
      return HttpResponse.json(
        { success: false, data: null, error: { code: 'I001', message: `품목을 찾을 수 없습니다: ${params.code}` } },
        { status: 404 },
      )
    }
    return HttpResponse.json({ success: true, data: item, error: null })
  }),
]
