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

  http.post('/api/items', async ({ request }) => {
    const body = (await request.json()) as (typeof items)[number]
    if (items.some((item) => item.code === body.code)) {
      return HttpResponse.json(
        { success: false, data: null, error: { code: 'I002', message: '이미 등록된 품목 코드입니다.' } },
        { status: 409 },
      )
    }
    const created = { ...body, id: items.length + 1, active: true }
    items.push(created)
    return HttpResponse.json({ success: true, data: created, error: null })
  }),

  http.get('/api/storage-locations', () =>
    HttpResponse.json({
      success: true,
      data: [
        { code: 'EXT', name: '외부', locationType: 'EXTERNAL', grade: null, active: true },
        { code: '1100', name: '투입대기', locationType: 'INPUT', grade: null, active: true },
        { code: '1200', name: '재공', locationType: 'WIP', grade: null, active: true },
        { code: '3100', name: '완제품 A', locationType: 'FG', grade: 'A', active: true },
        { code: '3200', name: '완제품 B', locationType: 'FG', grade: 'B', active: true },
        { code: '3300', name: '완제품 C', locationType: 'FG', grade: 'C', active: true },
        { code: '9000', name: '폐기', locationType: 'SCRAP', grade: 'NG', active: true },
      ],
      error: null,
    }),
  ),

  http.get('/api/location-mappings', () =>
    HttpResponse.json({
      success: true,
      data: [
        { externalCode: 'F1-IN', erpCode: '1100', external: false },
        { externalCode: 'F1-WIP', erpCode: '1200', external: false },
        { externalCode: 'FG-A', erpCode: '3100', external: false },
        { externalCode: 'FG-B', erpCode: '3200', external: false },
        { externalCode: 'FG-C', erpCode: '3300', external: false },
        { externalCode: 'OUTSIDE', erpCode: 'EXT', external: true },
        { externalCode: 'SCRAP', erpCode: '9000', external: false },
      ],
      error: null,
    }),
  ),

  http.get('/api/grade-yields', () =>
    HttpResponse.json({
      success: true,
      data: [
        { itemCode: 'CELL-P55', grade: 'A', ratio: 0.85, effectiveFrom: '2026-01-01' },
        { itemCode: 'CELL-P55', grade: 'B', ratio: 0.08, effectiveFrom: '2026-01-01' },
        { itemCode: 'CELL-P55', grade: 'C', ratio: 0.04, effectiveFrom: '2026-01-01' },
        { itemCode: 'CELL-P55', grade: 'NG', ratio: 0.03, effectiveFrom: '2026-01-01' },
      ],
      error: null,
    }),
  ),

  http.get('/api/partners', () =>
    HttpResponse.json({
      success: true,
      data: [
        { code: 'CUST-MOD1', name: '모듈 공장', partnerType: 'CUSTOMER', active: true },
        { code: 'SUP-ASM1', name: '조립동', partnerType: 'SUPPLIER', active: true },
      ],
      error: null,
    }),
  ),

  http.get('/api/stocks/by-grade', () =>
    HttpResponse.json({
      success: true,
      data: [{ grade: 'A', quantity: 0, available: 0 }],
      error: null,
    }),
  ),

  http.get('/api/stocks', () =>
    HttpResponse.json({
      success: true,
      data: { content: [], page: 0, size: 50, totalElements: 0, totalPages: 0 },
      error: null,
    }),
  ),

  http.get('/api/stock-transactions', () =>
    HttpResponse.json({
      success: true,
      data: { content: [], page: 0, size: 50, totalElements: 0, totalPages: 0 },
      error: null,
    }),
  ),

  http.post('/api/stock-adjustments', async ({ request }) => {
    const body = (await request.json()) as { reason?: string; quantity?: number }
    if (!body.reason) {
      return HttpResponse.json(
        { success: false, data: null, error: { code: 'C001', message: '입력값이 올바르지 않습니다.' } },
        { status: 400 },
      )
    }
    if ((body.quantity ?? 0) < 0) {
      return HttpResponse.json(
        { success: false, data: null, error: { code: 'S001', message: '재고가 부족합니다.' } },
        { status: 422 },
      )
    }
    return HttpResponse.json({ success: true, data: null, error: null })
  }),

  http.get('/api/sales-orders', () =>
    HttpResponse.json({
      success: true,
      data: { content: [], page: 0, size: 50, totalElements: 0, totalPages: 0 },
      error: null,
    }),
  ),

  http.post('/api/sales-orders', () =>
    HttpResponse.json({
      success: true,
      data: {
        orderNo: 'SO2612200001',
        partnerCode: 'CUST-MOD1',
        dueDate: '2026-12-20',
        status: 'DRAFT',
        lines: [{ id: 1, lineNo: 1, itemCode: 'CELL-P55', grade: 'A', quantity: 1 }],
      },
      error: null,
    }),
  ),

  http.post('/api/sales-orders/:orderNo/confirm', ({ params }) =>
    HttpResponse.json({
      success: true,
      data: { orderNo: params.orderNo, status: 'CONFIRMED', lines: [] },
      error: null,
    }),
  ),

  http.get('/api/shipment-orders', () =>
    HttpResponse.json({
      success: true,
      data: { content: [], page: 0, size: 50, totalElements: 0, totalPages: 0 },
      error: null,
    }),
  ),

  http.post('/api/shipment-orders', () =>
    HttpResponse.json({
      success: true,
      data: { shipmentNo: 'SHP2612200001', status: 'DRAFT', changeSeq: null },
      error: null,
    }),
  ),

  http.post('/api/shipment-orders/:shipmentNo/release', ({ params }) =>
    HttpResponse.json({
      success: true,
      data: { shipmentNo: params.shipmentNo, status: 'RELEASED', changeSeq: 1 },
      error: null,
    }),
  ),

  http.post('/api/shipment-orders/:shipmentNo/close', ({ params }) =>
    HttpResponse.json({
      success: true,
      data: { shipmentNo: params.shipmentNo, status: 'CLOSED', changeSeq: 2 },
      error: null,
    }),
  ),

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
