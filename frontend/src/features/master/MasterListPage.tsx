import type { ColDef } from 'ag-grid-community'
import { useMemo } from 'react'
import { useQuery } from '@tanstack/react-query'
import { apiGet } from '../../api/client'
import { DataGrid } from '../../components/grid/DataGrid'

interface MasterListPageProps<T> {
  title: string
  path: string
  columns: ColDef<T>[]
  rowIdField: keyof T & string
}

export function MasterListPage<T>({ title, path, columns, rowIdField }: MasterListPageProps<T>) {
  const { data, isLoading, error } = useQuery({
    queryKey: [path],
    queryFn: () => apiGet<T[]>(path),
  })
  const columnDefs = useMemo(() => columns, [columns])

  return (
    <section>
      <h2>{title}</h2>
      {error && <p className="error">{error.message}</p>}
      <DataGrid<T> rowData={data} columnDefs={columnDefs} loading={isLoading} rowIdField={rowIdField} pagination={false} />
    </section>
  )
}
