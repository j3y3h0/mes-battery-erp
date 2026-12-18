import type { ColDef } from 'ag-grid-community'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useMemo, useState } from 'react'
import { apiGet, apiSend } from '../../api/client'
import { DataGrid } from '../../components/grid/DataGrid'
import { DocumentLineGrid, type LineRow } from '../../components/grid/DocumentLineGrid'

interface SalesLine extends LineRow {
  itemCode: string
  grade: string
  quantity: number
}

interface SalesOrder {
  orderNo: string
  partnerCode: string
  dueDate: string
  status: string
  lines: { id: number; lineNo: number; itemCode: string; grade: string; quantity: number }[]
}

interface Page<T> {
  content: T[]
}

export function SalesOrderPage() {
  const queryClient = useQueryClient()
  const orders = useQuery({
    queryKey: ['sales-orders'],
    queryFn: () => apiGet<Page<SalesOrder>>('/api/sales-orders', { page: '0', size: '50', sort: 'id,desc' }),
  })
  const [partnerCode, setPartnerCode] = useState('CUST-MOD1')
  const [dueDate, setDueDate] = useState('2026-12-20')
  const [lines, setLines] = useState<SalesLine[]>([{ lineNo: 1, itemCode: 'CELL-P55', grade: 'A', quantity: 1 }])
  const columns = useMemo<ColDef<SalesLine>[]>(
    () => [
      { field: 'lineNo', headerName: '행', width: 80 },
      { field: 'itemCode', headerName: '품목' },
      { field: 'grade', headerName: '등급', width: 90 },
      { field: 'quantity', headerName: '수량', type: 'number' },
    ],
    [],
  )
  const create = useMutation({
    mutationFn: () =>
      apiSend<SalesOrder>('POST', '/api/sales-orders', {
        partnerCode,
        dueDate,
        lines: lines.map(({ itemCode, grade, quantity }) => ({ itemCode, grade, quantity })),
      }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['sales-orders'] })
    },
  })
  const confirm = useMutation({
    mutationFn: (orderNo: string) => apiSend<SalesOrder>('POST', `/api/sales-orders/${orderNo}/confirm`),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['sales-orders'] })
    },
  })

  return (
    <section>
      <h2>수주</h2>
      <form
        className="item-form"
        onSubmit={(event) => {
          event.preventDefault()
          create.mutate()
        }}
      >
        <input value={partnerCode} onChange={(event) => setPartnerCode(event.target.value)} />
        <input type="date" value={dueDate} onChange={(event) => setDueDate(event.target.value)} />
        <button type="submit" disabled={create.isPending}>
          등록
        </button>
        {create.error && <p className="error">{create.error.message}</p>}
      </form>
      <DocumentLineGrid
        columnDefs={columns}
        rows={lines}
        onChange={setLines}
        createRow={(lineNo) => ({ lineNo, itemCode: 'CELL-P55', grade: 'A', quantity: 1 })}
      />
      {orders.error && <p className="error">{orders.error.message}</p>}
      <DataGrid<SalesOrder>
        rowData={orders.data?.content}
        columnDefs={[
          { field: 'orderNo', headerName: '수주번호', type: 'code' },
          { field: 'partnerCode', headerName: '고객', width: 140 },
          { field: 'dueDate', headerName: '납기', width: 130 },
          { field: 'status', headerName: '상태', width: 140 },
          {
            headerName: '라인',
            flex: 1,
            valueGetter: (params) =>
              params.data?.lines.map((line) => `#${line.id} ${line.itemCode}/${line.grade}/${line.quantity}`).join(', '),
          },
        ]}
        loading={orders.isLoading}
        rowIdField="orderNo"
        onRowClicked={(order) => {
          if (order.status === 'DRAFT') confirm.mutate(order.orderNo)
        }}
      />
    </section>
  )
}
