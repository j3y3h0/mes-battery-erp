import type { ColDef } from 'ag-grid-community'
import { useMemo, useState } from 'react'
import { useItems } from '../../api/items'
import type { Item, ItemType } from '../../api/types'
import { DataGrid } from '../../components/grid/DataGrid'

const itemTypeLabels: Record<ItemType, string> = {
  RAW_MATERIAL: '원자재',
  SEMI_FINISHED: '반제품',
  FINISHED_GOOD: '완제품',
}

export function ItemListPage() {
  const [itemType, setItemType] = useState<ItemType | undefined>()
  const { data: items, isLoading, error } = useItems(itemType)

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
      { field: 'active', headerName: '사용', type: 'yn' },
    ],
    [],
  )

  return (
    <section>
      <h2>품목 관리</h2>
      <div className="toolbar">
        <select
          value={itemType ?? ''}
          onChange={(e) => setItemType((e.target.value || undefined) as ItemType | undefined)}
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
      <DataGrid<Item> rowData={items} columnDefs={columnDefs} loading={isLoading} />
    </section>
  )
}
