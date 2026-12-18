import { useCallback, useMemo, useRef, useState, type ReactNode } from 'react'
import { ToastContainer, type ToastMessage } from '../components/toast-container/ToastContainer.tsx'
import { ToastContext, type ToastApi } from '../context/toast-context.ts'

const maxStoredToasts = 10

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<ToastMessage[]>([])
  const counterRef = useRef(0)

  const dismiss = useCallback((id: string) => {
    setToasts((previous) => previous.filter((toast) => toast.id !== id))
  }, [])

  const push = useCallback((toast: Omit<ToastMessage, 'id'>) => {
    counterRef.current += 1
    const id = `toast-${Date.now()}-${counterRef.current}`
    setToasts((previous) => [...previous, { ...toast, id }].slice(-maxStoredToasts))
  }, [])

  const api = useMemo<ToastApi>(
    () => ({
      push,
      dismiss,
      info: (title, description) => push({ title, description, tone: 'info' }),
      success: (title, description) => push({ title, description, tone: 'success' }),
      error: (title, description) => push({ title, description, tone: 'error' }),
    }),
    [push, dismiss],
  )

  return (
    <ToastContext.Provider value={api}>
      {children}
      <ToastContainer toasts={toasts} onDismiss={dismiss} maxVisible={3} />
    </ToastContext.Provider>
  )
}
