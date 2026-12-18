import type { ColDef } from 'ag-grid-community'
import { useMemo, useState } from 'react'
import { useItems } from '../../api/items'
import type { Item, ItemType } from '../../api/types'
import { loadSession } from '../../api/session'
import { DataGrid } from '../../components/grid/DataGrid'
import { ItemForm } from './ItemForm'

const itemTypeLabels: Record<ItemType, string> = {
  RAW_MATERIAL: '원자재',
  SEMI_FINISHED: '반제품',
  FINISHED_GOOD: '완제품',
}

export function ItemListPage() {
  const [itemType, setItemType] = useState<ItemType | undefined>()
  const [page, setPage] = useState(0)
  const { data, isLoading, error } = useItems(itemType, page)
  const items = data?.content

  const columnDefs = useMemo<ColDef<Item>[]>(
    () => [
      { field: 'code', headerName: '품목코드', type: 'code' },
      { field: 'name', headerName: '품목명', flex: 1, minWidth: 180 },
      {
        field: 'itemType',
        headerName: '유형',
        width: 110,
        valueFormatter: (p) => (p.value ? itemTypeLabels[p.value as ItemType] : ''),
      },
      { field: 'unit', headerName: '단위', width: 90 },
      { field: 'safetyStock', headerName: '안전재고', type: 'number', width: 130 },
      { field: 'lotManaged', headerName: 'LOT 관리', type: 'yn', width: 110 },
      { field: 'mesManaged', headerName: 'MES', type: 'yn', width: 90 },
      { field: 'active', headerName: '사용', type: 'yn' },
    ],
    [],
  )

  return (
    <section>
      <h2>품목 관리</h2>
      {loadSession()?.role === 'ADMIN' && <ItemForm />}
      <div className="toolbar">
        <select
          value={itemType ?? ''}
          onChange={(e) => {
            setItemType((e.target.value || undefined) as ItemType | undefined)
            setPage(0)
          }}
        >
          <option value="">전체</option>
          {Object.entries(itemTypeLabels).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
      </div>

      {error && <p className="error">{error.message}</p>}
      <DataGrid<Item>
        rowData={items}
        columnDefs={columnDefs}
        loading={isLoading}
        csvFileName="items.csv"
        pagination={false}
      />
      <div className="toolbar pager">
        <button type="button" onClick={() => setPage((current) => Math.max(0, current - 1))} disabled={page === 0}>
          이전
        </button>
        <span>
          {page + 1} / {Math.max(data?.totalPages ?? 1, 1)} ({data?.totalElements ?? 0}건)
        </span>
        <button
          type="button"
          onClick={() => setPage((current) => current + 1)}
          disabled={data == null || page + 1 >= data.totalPages}
        >
          다음
        </button>
      </div>
    </section>
  )
}
