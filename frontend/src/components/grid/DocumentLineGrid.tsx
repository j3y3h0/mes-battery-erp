import type { ColDef } from 'ag-grid-community'
import { useState } from 'react'
import { DataGrid } from './DataGrid'

export interface LineRow {
  lineNo: number
}

interface DocumentLineGridProps<T extends LineRow> {
  columnDefs: ColDef<T>[]
  rows: T[]
  onChange: (rows: T[]) => void
  createRow: (lineNo: number) => T
}

/**
 * 수주·출하지시처럼 헤더 아래 라인을 그리드로 넣는 패턴.
 * 화면은 AgGridReact 대신 이 컴포넌트를 쓴다.
 */
export function DocumentLineGrid<T extends LineRow>({
  columnDefs,
  rows,
  onChange,
  createRow,
}: DocumentLineGridProps<T>) {
  const [selected, setSelected] = useState<number | null>(null)

  const addRow = () => {
    const lineNo = rows.reduce((max, row) => Math.max(max, row.lineNo), 0) + 1
    onChange([...rows, createRow(lineNo)])
  }

  const removeRow = () => {
    if (selected == null) return
    onChange(rows.filter((row) => row.lineNo !== selected))
    setSelected(null)
  }

  return (
    <div>
      <div className="toolbar">
        <button type="button" onClick={addRow}>
          행 추가
        </button>
        <button type="button" onClick={removeRow} disabled={selected == null}>
          행 삭제
        </button>
      </div>
      <DataGrid<T>
        rowData={rows}
        columnDefs={columnDefs}
        rowIdField="lineNo"
        height={280}
        pagination={false}
        editable
        onRowClicked={(row) => setSelected(row.lineNo)}
        onRowEdited={(row) => onChange(rows.map((current) => (current.lineNo === row.lineNo ? row : current)))}
      />
    </div>
  )
}
