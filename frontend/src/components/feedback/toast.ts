export type ToastTone = 'error' | 'info'

export interface ToastMessage {
  id: number
  message: string
  tone: ToastTone
}

type Listener = (toast: ToastMessage) => void

const listeners = new Set<Listener>()
let nextId = 1

export const toast = {
  show(message: string, tone: ToastTone = 'info') {
    const item: ToastMessage = { id: nextId++, message, tone }
    listeners.forEach((listener) => listener(item))
  },
  error(message: string) {
    this.show(message, 'error')
  },
  subscribe(listener: Listener) {
    listeners.add(listener)
    return () => {
      listeners.delete(listener)
    }
  },
}
