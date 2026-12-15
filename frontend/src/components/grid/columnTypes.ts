import type { ColTypeDef, ValueFormatterParams } from 'ag-grid-community'

const numberFormatter = new Intl.NumberFormat('ko-KR', { maximumFractionDigits: 4 })

// columnDefs에서 type: 'number' 처럼 재사용하는 컬럼 타입
export const erpColumnTypes: Record<string, ColTypeDef> = {
  number: {
    cellClass: 'ag-right-aligned-cell',
    headerClass: 'ag-right-aligned-header',
    filter: 'agNumberColumnFilter',
    valueFormatter: (p: ValueFormatterParams) =>
      p.value === null || p.value === undefined ? '' : numberFormatter.format(Number(p.value)),
  },
  code: {
    width: 130,
    pinned: 'left',
  },
  // boolean 컬럼: AG Grid가 boolean을 자동 추론해 읽기 전용 체크박스로 그린다. 가운데 정렬만 지정
  yn: {
    width: 90,
    cellClass: 'ag-center-cell',
  },
}
