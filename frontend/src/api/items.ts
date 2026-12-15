import { useQuery } from '@tanstack/react-query'
import { apiGet } from './client'
import type { Item, ItemType } from './types'

export function useItems(itemType?: ItemType) {
  return useQuery({
    queryKey: ['items', itemType ?? 'ALL'],
    queryFn: () => apiGet<Item[]>('/api/items', { itemType }),
  })
}
