import { AG_GRID_LOCALE_KR } from '@ag-grid-community/locale'
import type { ColDef, GetRowIdParams, GridOptions, RowDoubleClickedEvent } from 'ag-grid-community'
import { AgGridReact } from 'ag-grid-react'
import { useMemo } from 'react'
import { erpGridTheme } from './agGridSetup'
import { erpColumnTypes } from './columnTypes'

export interface DataGridProps<T> {
  rowData: T[] | undefined
  columnDefs: ColDef<T>[]
  loading?: boolean
  /** 행 식별 필드 (기본 id). 재조회 시 선택/스크롤 상태 유지에 필요 */
  rowIdField?: keyof T & string
  height?: number | string
  pagination?: boolean
  onRowDoubleClicked?: (row: T) => void
}

/**
 * 프로젝트 공통 그리드. 화면에서는 AgGridReact를 직접 쓰지 말고 이 컴포넌트를 사용한다.
 */
export function DataGrid<T>({
  rowData,
  columnDefs,
  loading = false,
  rowIdField = 'id' as keyof T & string,
  height = 520,
  pagination = true,
  onRowDoubleClicked,
}: DataGridProps<T>) {
  const defaultColDef = useMemo<ColDef<T>>(
    () => ({ sortable: true, filter: true, resizable: true, minWidth: 80 }),
    [],
  )

  return (
    <div style={{ height }}>
      <AgGridReact<T>
        theme={erpGridTheme}
        localeText={AG_GRID_LOCALE_KR}
        rowData={rowData}
        columnDefs={columnDefs}
        columnTypes={erpColumnTypes as GridOptions<T>['columnTypes']}
        defaultColDef={defaultColDef}
        loading={loading}
        getRowId={(p: GetRowIdParams<T>) => String(p.data[rowIdField])}
        pagination={pagination}
        paginationPageSize={50}
        paginationPageSizeSelector={[20, 50, 100]}
        rowSelection={{ mode: 'singleRow', checkboxes: false, enableClickSelection: true }}
        onRowDoubleClicked={(e: RowDoubleClickedEvent<T>) => e.data && onRowDoubleClicked?.(e.data)}
      />
    </div>
  )
}
