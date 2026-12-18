import { zodResolver } from '@hookform/resolvers/zod'
import type { ColDef } from 'ag-grid-community'
import { useQuery, useQueryClient, useMutation } from '@tanstack/react-query'
import { useMemo } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { apiGet, apiSend } from '../../api/client'
import { loadSession } from '../../api/session'
import { DataGrid } from '../../components/grid/DataGrid'

interface GradeStock {
  grade: string | null
  quantity: number
  available: number
}

interface StockBalance {
  id: number
  itemCode: string
  itemName: string
  locationCode: string
  locationName: string
  grade: string | null
  quantity: number
  allocatedQuantity: number
  available: number
}

interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

const adjustmentSchema = z.object({
  itemCode: z.string().trim().min(1, '품목을 입력하세요'),
  locationCode: z.string().trim().min(1, '위치를 입력하세요'),
  quantity: z.number().refine((value) => value !== 0, '0은 조정할 수 없습니다'),
  reason: z.string().trim().min(1, '사유를 입력하세요'),
  bizDate: z.string().min(1, '일자를 입력하세요'),
})

type AdjustmentValues = z.infer<typeof adjustmentSchema>

export function StockPage() {
  const grades = useQuery({
    queryKey: ['stocks', 'by-grade'],
    queryFn: () => apiGet<GradeStock[]>('/api/stocks/by-grade'),
  })
  const balances = useQuery({
    queryKey: ['stocks', 'balances'],
    queryFn: () => apiGet<Page<StockBalance>>('/api/stocks', { page: '0', size: '200', sort: 'id,asc' }),
  })
  const gradeColumns = useMemo<ColDef<GradeStock>[]>(
    () => [
      { field: 'grade', headerName: '등급', type: 'code' },
      { field: 'quantity', headerName: '재고', type: 'number' },
      { field: 'available', headerName: '가용', type: 'number' },
    ],
    [],
  )
  const balanceColumns = useMemo<ColDef<StockBalance>[]>(
    () => [
      { field: 'itemCode', headerName: '품목', type: 'code' },
      { field: 'locationCode', headerName: '위치', width: 110 },
      { field: 'grade', headerName: '등급', width: 90 },
      { field: 'quantity', headerName: '재고', type: 'number' },
      { field: 'allocatedQuantity', headerName: '할당', type: 'number' },
      { field: 'available', headerName: '가용', type: 'number' },
    ],
    [],
  )
  const session = loadSession()
  const canAdjust = session?.role === 'ADMIN' || session?.role === 'WAREHOUSE'

  return (
    <section>
      <h2>현재고</h2>
      {grades.error && <p className="error">{grades.error.message}</p>}
      <DataGrid<GradeStock>
        rowData={grades.data}
        columnDefs={gradeColumns}
        loading={grades.isLoading}
        rowIdField="grade"
        height={220}
        pagination={false}
      />
      <h2>저장위치</h2>
      {balances.error && <p className="error">{balances.error.message}</p>}
      {canAdjust && <AdjustmentForm />}
      <DataGrid<StockBalance>
        rowData={balances.data?.content}
        columnDefs={balanceColumns}
        loading={balances.isLoading}
        csvFileName="stocks.csv"
        pagination={false}
      />
    </section>
  )
}

function AdjustmentForm() {
  const queryClient = useQueryClient()
  const form = useForm<AdjustmentValues>({
    resolver: zodResolver(adjustmentSchema),
    defaultValues: { itemCode: 'CELL-P55', locationCode: '3100', quantity: 0, reason: '', bizDate: '2026-12-18' },
  })
  const adjust = useMutation({
    mutationFn: (values: AdjustmentValues) => apiSend<null>('POST', '/api/stock-adjustments', values),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['stocks'] })
      form.reset({ ...form.getValues(), quantity: 0, reason: '' })
    },
  })

  return (
    <form className="item-form" onSubmit={form.handleSubmit((values) => adjust.mutate(values))}>
      <input placeholder="품목" {...form.register('itemCode')} />
      <input placeholder="위치" {...form.register('locationCode')} />
      <input type="number" step="0.0001" {...form.register('quantity', { valueAsNumber: true })} />
      <input placeholder="사유" {...form.register('reason')} />
      <input type="date" {...form.register('bizDate')} />
      <button type="submit" disabled={adjust.isPending}>
        조정
      </button>
      {adjust.error && <p className="error">{adjust.error.message}</p>}
    </form>
  )
}
