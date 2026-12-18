import { useEffect, useState } from 'react'
import { toast, type ToastMessage } from './toast'

export function ToastHost() {
  const [items, setItems] = useState<ToastMessage[]>([])

  useEffect(() => {
    return toast.subscribe((item) => {
      setItems((current) => [...current, item])
      window.setTimeout(() => {
        setItems((current) => current.filter((toastItem) => toastItem.id !== item.id))
      }, 4000)
    })
  }, [])

  if (items.length === 0) return null

  return (
    <div className="toast-stack" role="status">
      {items.map((item) => (
        <div key={item.id} className={`toast toast-${item.tone}`}>
          {item.message}
        </div>
      ))}
    </div>
  )
}
