import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { apiGet, apiSend } from '../../api/client'
import { DataGrid } from '../../components/grid/DataGrid'

interface GradeStock {
  grade: string | null
  quantity: number
  available: number
}

interface Shipment {
  shipmentNo: string
  itemCode: string
  grade: string
  quantity: number
  status: string
  changeSeq: number | null
  shipDate: string
}

interface Page<T> {
  content: T[]
}

export function ShipmentOrderPage() {
  const queryClient = useQueryClient()
  const grades = useQuery({
    queryKey: ['stocks', 'by-grade'],
    queryFn: () => apiGet<GradeStock[]>('/api/stocks/by-grade'),
  })
  const orders = useQuery({
    queryKey: ['shipment-orders'],
    queryFn: () => apiGet<Page<Shipment>>('/api/shipment-orders', { page: '0', size: '50', sort: 'id,desc' }),
  })
  const [lineId, setLineId] = useState('')
  const [quantity, setQuantity] = useState('1')
  const [shipDate, setShipDate] = useState('2026-12-20')
  const refresh = async () => {
    await queryClient.invalidateQueries({ queryKey: ['shipment-orders'] })
    await queryClient.invalidateQueries({ queryKey: ['stocks'] })
  }
  const create = useMutation({
    mutationFn: () =>
      apiSend<Shipment>('POST', '/api/shipment-orders', {
        salesOrderLineId: Number(lineId),
        quantity: Number(quantity),
        shipDate,
      }),
    onSuccess: refresh,
  })
  const release = useMutation({
    mutationFn: (shipmentNo: string) => apiSend<Shipment>('POST', `/api/shipment-orders/${shipmentNo}/release`),
    onSuccess: refresh,
  })
  const close = useMutation({
    mutationFn: (shipmentNo: string) => apiSend<Shipment>('POST', `/api/shipment-orders/${shipmentNo}/close`),
    onSuccess: refresh,
  })
  const error = create.error ?? release.error ?? close.error

  return (
    <section>
      <h2>출하지시</h2>
      <p>
        등급 가용재고{' '}
        {grades.data?.map((row) => `${row.grade ?? '-'}:${row.available}`).join(' · ') || '없음'}
      </p>
      <form
        className="item-form"
        onSubmit={(event) => {
          event.preventDefault()
          create.mutate()
        }}
      >
        <input placeholder="수주 라인 ID" value={lineId} onChange={(event) => setLineId(event.target.value)} />
        <input value={quantity} onChange={(event) => setQuantity(event.target.value)} />
        <input type="date" value={shipDate} onChange={(event) => setShipDate(event.target.value)} />
        <button type="submit">등록</button>
      </form>
      {error && <p className="error">{error.message}</p>}
      <DataGrid<Shipment>
        rowData={orders.data?.content}
        columnDefs={[
          { field: 'shipmentNo', headerName: '출하지시', type: 'code' },
          { field: 'itemCode', headerName: '품목', width: 140 },
          { field: 'grade', headerName: '등급', width: 90 },
          { field: 'quantity', headerName: '수량', type: 'number' },
          { field: 'status', headerName: '상태', width: 140 },
          { field: 'changeSeq', headerName: '변경순번', type: 'number' },
        ]}
        loading={orders.isLoading}
        rowIdField="shipmentNo"
        onRowClicked={(order) => {
          if (order.status === 'DRAFT') release.mutate(order.shipmentNo)
          if (order.status === 'RELEASED' || order.status === 'PARTIALLY_SHIPPED') close.mutate(order.shipmentNo)
        }}
      />
    </section>
  )
}
