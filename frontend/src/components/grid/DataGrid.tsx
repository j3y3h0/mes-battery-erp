import { AG_GRID_LOCALE_KR } from '@ag-grid-community/locale'
import type { ColDef, GetRowIdParams, GridOptions, RowClickedEvent, RowDoubleClickedEvent } from 'ag-grid-community'
import { AgGridReact } from 'ag-grid-react'
import { useMemo, useRef } from 'react'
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
  /** 지정하면 CSV 내보내기 버튼을 보여 준다 */
  csvFileName?: string
  editable?: boolean
  onRowClicked?: (row: T) => void
  onRowEdited?: (row: T) => void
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
  csvFileName,
  editable = false,
  onRowClicked,
  onRowEdited,
  onRowDoubleClicked,
}: DataGridProps<T>) {
  const gridRef = useRef<AgGridReact<T>>(null)
  const defaultColDef = useMemo<ColDef<T>>(
    () => ({ sortable: true, filter: true, resizable: true, minWidth: 80, editable }),
    [editable],
  )

  return (
    <div>
      {csvFileName && (
        <div className="toolbar">
          <button type="button" onClick={() => gridRef.current?.api.exportDataAsCsv({ fileName: csvFileName })}>
            CSV
          </button>
        </div>
      )}
      <div style={{ height }}>
        <AgGridReact<T>
          ref={gridRef}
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
          singleClickEdit={editable}
          stopEditingWhenCellsLoseFocus={editable}
          rowSelection={{ mode: 'singleRow', checkboxes: false, enableClickSelection: true }}
          onRowClicked={(event: RowClickedEvent<T>) => event.data && onRowClicked?.(event.data)}
          onCellValueChanged={(event) => event.data && onRowEdited?.(event.data)}
          onRowDoubleClicked={(e: RowDoubleClickedEvent<T>) => e.data && onRowDoubleClicked?.(e.data)}
        />
      </div>
    </div>
  )
}
