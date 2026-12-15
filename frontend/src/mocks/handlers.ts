import { http, HttpResponse } from 'msw'
import { items } from './data/items'

export const handlers = [
  http.get('/api/items', ({ request }) => {
    const itemType = new URL(request.url).searchParams.get('itemType')
    const data = itemType ? items.filter((item) => item.itemType === itemType) : items
    return HttpResponse.json({ success: true, data, error: null })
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
