import type { ColDef } from 'ag-grid-community'
import { useMemo } from 'react'
import { useQuery } from '@tanstack/react-query'
import { apiGet } from '../../api/client'
import type { ItemPage } from '../../api/types'
import { DataGrid } from '../../components/grid/DataGrid'

interface AuditLog {
  revision: number
  revisionType: string
  revisedAt: string
  entityName: string
  entityId: number
  changedBy: string
  summary: string
}

type AuditPage = Omit<ItemPage, 'content'> & { content: AuditLog[] }

export function AuditLogPage() {
  const { data, isLoading, error } = useQuery({
    queryKey: ['audit-logs'],
    queryFn: () => apiGet<AuditPage>('/api/audit-logs', { page: '0', size: '50' }),
  })

  const columnDefs = useMemo<ColDef<AuditLog>[]>(
    () => [
      { field: 'revision', headerName: '리비전', width: 110 },
      { field: 'revisionType', headerName: '유형', width: 100 },
      { field: 'entityName', headerName: '엔티티', width: 120 },
      { field: 'summary', headerName: '내용', flex: 1, minWidth: 180 },
      { field: 'changedBy', headerName: '변경자', width: 120 },
      { field: 'revisedAt', headerName: '시각', width: 220 },
    ],
    [],
  )

  return (
    <section>
      <h2>감사 로그</h2>
      {error && <p className="error">{error.message}</p>}
      <DataGrid<AuditLog>
        rowData={data?.content}
        columnDefs={columnDefs}
        loading={isLoading}
        rowIdField="revision"
        pagination={false}
      />
    </section>
  )
}
