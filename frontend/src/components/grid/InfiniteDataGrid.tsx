import { AG_GRID_LOCALE_KR } from '@ag-grid-community/locale'
import type { ColDef, GetRowIdParams, GridOptions, IDatasource } from 'ag-grid-community'
import { AgGridReact } from 'ag-grid-react'
import { useMemo } from 'react'
import { erpGridTheme } from './agGridSetup'
import { erpColumnTypes } from './columnTypes'

export interface InfinitePage<T> {
  rows: T[]
  total: number
}

interface InfiniteDataGridProps<T> {
  columnDefs: ColDef<T>[]
  /** start 이상 end 미만. 호출부는 참조를 안정적으로 유지한다. */
  loadPage: (start: number, end: number) => Promise<InfinitePage<T>>
  rowIdField?: keyof T & string
  height?: number | string
}

/**
 * 재고 원장, I/F 로그처럼 큰 목록용 Infinite Row Model 래퍼.
 */
export function InfiniteDataGrid<T>({
  columnDefs,
  loadPage,
  rowIdField = 'id' as keyof T & string,
  height = 520,
}: InfiniteDataGridProps<T>) {
  const defaultColDef = useMemo<ColDef<T>>(
    () => ({ sortable: false, filter: false, resizable: true, minWidth: 80 }),
    [],
  )

  const datasource = useMemo<IDatasource>(
    () => ({
      getRows(params) {
        const start = params.startRow ?? 0
        const end = params.endRow ?? start
        loadPage(start, end)
          .then(({ rows, total }) => params.successCallback(rows, total))
          .catch(() => params.failCallback())
      },
    }),
    [loadPage],
  )

  return (
    <div style={{ height }}>
      <AgGridReact<T>
        theme={erpGridTheme}
        localeText={AG_GRID_LOCALE_KR}
        columnDefs={columnDefs}
        columnTypes={erpColumnTypes as GridOptions<T>['columnTypes']}
        defaultColDef={defaultColDef}
        rowModelType="infinite"
        datasource={datasource}
        cacheBlockSize={50}
        getRowId={(params: GetRowIdParams<T>) => String(params.data[rowIdField])}
      />
    </div>
  )
}
