import type { components } from './schema'

type ItemSchema = components['schemas']['ItemResponse']
type ItemPageSchema = components['schemas']['PageResponseItemResponse']

export type ItemType = NonNullable<ItemSchema['itemType']>

/** OpenAPI `ItemResponse`. 응답 필드는 항상 채워져 온다. */
export type Item = Required<ItemSchema> & { mesManaged: boolean }

export type ItemPage = Omit<Required<ItemPageSchema>, 'content'> & {
  content: Item[]
}

export interface ApiResponse<T> {
  success: boolean
  data: T | null
  error: components['schemas']['ErrorBody'] | null
}
