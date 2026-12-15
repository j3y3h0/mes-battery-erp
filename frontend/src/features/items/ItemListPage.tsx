import { useState } from 'react'
import { useItems } from '../../api/items'
import type { ItemType } from '../../api/types'

const itemTypeLabels: Record<ItemType, string> = {
  RAW_MATERIAL: '원자재',
  SEMI_FINISHED: '반제품',
  FINISHED_GOOD: '완제품',
}

export function ItemListPage() {
  const [itemType, setItemType] = useState<ItemType | undefined>()
  const { data: items = [], isLoading, error } = useItems(itemType)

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
      {isLoading ? (
        <p>불러오는 중...</p>
      ) : (
        <table className="grid">
          <thead>
            <tr>
              <th>품목코드</th>
              <th>품목명</th>
              <th>유형</th>
              <th>단위</th>
              <th className="num">안전재고</th>
              <th>LOT 관리</th>
            </tr>
          </thead>
          <tbody>
            {items.map((item) => (
              <tr key={item.id}>
                <td>{item.code}</td>
                <td>{item.name}</td>
                <td>{itemTypeLabels[item.itemType]}</td>
                <td>{item.unit}</td>
                <td className="num">{item.safetyStock.toLocaleString()}</td>
                <td>{item.lotManaged ? 'Y' : 'N'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  )
}
