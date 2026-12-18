import { http, HttpResponse } from 'msw'
import { items } from './data/items'

export const handlers = [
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
