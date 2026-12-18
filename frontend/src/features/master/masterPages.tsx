import type { ColDef } from 'ag-grid-community'
import { MasterListPage } from './MasterListPage'

interface LocationRow {
  code: string
  name: string
  locationType: string
  grade: string | null
  active: boolean
}

interface MappingRow {
  externalCode: string
  erpCode: string
  external: boolean
}

interface YieldRow {
  itemCode: string
  grade: string
  ratio: number
  effectiveFrom: string
}

interface PartnerRow {
  code: string
  name: string
  partnerType: string
  active: boolean
}

const locationColumns: ColDef<LocationRow>[] = [
  { field: 'code', headerName: '코드', type: 'code' },
  { field: 'name', headerName: '이름', flex: 1 },
  { field: 'locationType', headerName: '유형', width: 120 },
  { field: 'grade', headerName: '등급', width: 90 },
  { field: 'active', headerName: '사용', type: 'yn' },
]

const mappingColumns: ColDef<MappingRow>[] = [
  { field: 'externalCode', headerName: 'MES', type: 'code' },
  { field: 'erpCode', headerName: 'ERP', width: 120 },
  { field: 'external', headerName: '외부', type: 'yn' },
]

const yieldColumns: ColDef<YieldRow>[] = [
  { field: 'itemCode', headerName: '품목', type: 'code' },
  { field: 'grade', headerName: '등급', width: 90 },
  { field: 'ratio', headerName: '비율', type: 'number' },
  { field: 'effectiveFrom', headerName: '적용 시작', width: 140 },
]

const partnerColumns: ColDef<PartnerRow>[] = [
  { field: 'code', headerName: '코드', type: 'code' },
  { field: 'name', headerName: '이름', flex: 1 },
  { field: 'partnerType', headerName: '구분', width: 120 },
  { field: 'active', headerName: '사용', type: 'yn' },
]

export function LocationPage() {
  return (
    <MasterListPage<LocationRow>
      title="저장위치"
      path="/api/storage-locations"
      columns={locationColumns}
      rowIdField="code"
    />
  )
}

export function MappingPage() {
  return (
    <MasterListPage<MappingRow>
      title="위치 매핑"
      path="/api/location-mappings"
      columns={mappingColumns}
      rowIdField="externalCode"
    />
  )
}

export function GradeYieldPage() {
  return (
    <MasterListPage<YieldRow> title="등급 비율" path="/api/grade-yields" columns={yieldColumns} rowIdField="grade" />
  )
}

export function PartnerPage() {
  return (
    <MasterListPage<PartnerRow> title="거래처" path="/api/partners" columns={partnerColumns} rowIdField="code" />
  )
}
