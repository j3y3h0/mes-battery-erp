import { useItems } from '../../api/items'

export function DashboardPage() {
  const { data, isLoading } = useItems(undefined, 0, 200)
  const items = data?.content ?? []

  const count = (type: string) => items.filter((item) => item.itemType === type).length

  return (
    <section>
      <h2>대시보드</h2>
      {isLoading ? (
        <p>불러오는 중...</p>
      ) : (
        <div className="cards">
          <div className="card">
            <span>원자재</span>
            <strong>{count('RAW_MATERIAL')}</strong>
          </div>
          <div className="card">
            <span>반제품</span>
            <strong>{count('SEMI_FINISHED')}</strong>
          </div>
          <div className="card">
            <span>완제품</span>
            <strong>{count('FINISHED_GOOD')}</strong>
          </div>
        </div>
      )}
    </section>
  )
}
