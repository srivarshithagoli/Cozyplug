import { createContext } from 'react'
import type { ToastMessage } from '../components/toast-container/ToastContainer.tsx'

export interface ToastApi {
  push: (toast: Omit<ToastMessage, 'id'>) => void
  info: (title: string, description?: string) => void
  success: (title: string, description?: string) => void
  error: (title: string, description?: string) => void
  dismiss: (id: string) => void
}

export const ToastContext = createContext<ToastApi | null>(null)
