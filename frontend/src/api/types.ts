// 백엔드 공통 응답 형식 (com.batteryerp.erp.common.api.ApiResponse)
export interface ApiResponse<T> {
  success: boolean
  data: T | null
  error: { code: string; message: string } | null
}

export type ItemType = 'RAW_MATERIAL' | 'SEMI_FINISHED' | 'FINISHED_GOOD'

export interface Item {
  id: number
  code: string
  name: string
  itemType: ItemType
  unit: string
  safetyStock: number
  lotManaged: boolean
  active: boolean
}
