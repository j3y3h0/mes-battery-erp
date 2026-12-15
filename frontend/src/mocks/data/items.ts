import type { Item } from '../../api/types'

// 백엔드 seed(R__seed_items.sql)와 같은 구성의 더미 데이터
export const items: Item[] = [
  { id: 1, code: 'RM-CAT-001', name: '양극재 NCM811', itemType: 'RAW_MATERIAL', unit: 'KG', safetyStock: 500, lotManaged: true, active: true },
  { id: 2, code: 'RM-ANO-001', name: '음극재 인조흑연', itemType: 'RAW_MATERIAL', unit: 'KG', safetyStock: 400, lotManaged: true, active: true },
  { id: 3, code: 'RM-SEP-001', name: '분리막 PE 16um', itemType: 'RAW_MATERIAL', unit: 'M', safetyStock: 3000, lotManaged: true, active: true },
  { id: 4, code: 'RM-ELY-001', name: '전해액 LiPF6', itemType: 'RAW_MATERIAL', unit: 'L', safetyStock: 200, lotManaged: true, active: true },
  { id: 5, code: 'SF-CEL-001', name: '양극 전극 롤', itemType: 'SEMI_FINISHED', unit: 'ROLL', safetyStock: 10, lotManaged: true, active: true },
  { id: 6, code: 'SF-AEL-001', name: '음극 전극 롤', itemType: 'SEMI_FINISHED', unit: 'ROLL', safetyStock: 10, lotManaged: true, active: true },
  { id: 7, code: 'FG-CEL-001', name: '파우치형 셀 60Ah', itemType: 'FINISHED_GOOD', unit: 'EA', safetyStock: 200, lotManaged: true, active: true },
  { id: 8, code: 'FG-MOD-001', name: '배터리 모듈 12S', itemType: 'FINISHED_GOOD', unit: 'EA', safetyStock: 20, lotManaged: true, active: true },
  { id: 9, code: 'FG-PCK-001', name: '배터리 팩 96S', itemType: 'FINISHED_GOOD', unit: 'EA', safetyStock: 5, lotManaged: true, active: true },
]
