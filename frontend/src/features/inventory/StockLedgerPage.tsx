import type { ColDef } from 'ag-grid-community'
import { useCallback, useMemo } from 'react'
import { apiGet } from '../../api/client'
import { InfiniteDataGrid, type InfinitePage } from '../../components/grid/InfiniteDataGrid'

interface StockTransaction {
  id: number
  itemCode: string
  locationCode: string
  signedQuantity: number
  movementType: string
  sourceType: string
  sourceRef: string
  reason: string | null
  bizDate: string
}

interface Page<T> {
  content: T[]
  totalElements: number
}

export function StockLedgerPage() {
  const columns = useMemo<ColDef<StockTransaction>[]>(
    () => [
      { field: 'bizDate', headerName: '일자', width: 130 },
      { field: 'itemCode', headerName: '품목', type: 'code' },
      { field: 'locationCode', headerName: '위치', width: 110 },
      { field: 'signedQuantity', headerName: '수량', type: 'number' },
      { field: 'movementType', headerName: '유형', width: 120 },
      { field: 'sourceType', headerName: '출처', width: 120 },
      { field: 'reason', headerName: '사유', flex: 1 },
    ],
    [],
  )
  const loadPage = useCallback(async (start: number, end: number): Promise<InfinitePage<StockTransaction>> => {
    const size = Math.max(end - start, 1)
    const page = Math.floor(start / size)
    const data = await apiGet<Page<StockTransaction>>('/api/stock-transactions', {
      page: String(page),
      size: String(size),
      sort: 'id,desc',
    })
    return { rows: data.content, total: data.totalElements }
  }, [])

  return (
    <section>
      <h2>재고 원장</h2>
      <InfiniteDataGrid<StockTransaction> columnDefs={columns} loadPage={loadPage} />
    </section>
  )
}
