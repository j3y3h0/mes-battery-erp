import { useQuery } from '@tanstack/react-query'
import { apiGet } from './client'
import type { ItemPage, ItemType } from './types'

export function useItems(itemType?: ItemType, page = 0, size = 50) {
  return useQuery({
    queryKey: ['items', itemType ?? 'ALL', page, size],
    queryFn: () =>
      apiGet<ItemPage>('/api/items', {
        itemType,
        page: String(page),
        size: String(size),
        sort: 'code,asc',
      }),
  })
}
