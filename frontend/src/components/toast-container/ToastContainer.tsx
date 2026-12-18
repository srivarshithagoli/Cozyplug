import { useEffect, useRef } from 'react'
import { AnimatePresence, motion, useReducedMotion } from 'framer-motion'
import { AlertOctagon, AlertTriangle, CircleCheck, Info, X, type LucideIcon } from 'lucide-react'
import styles from './ToastContainer.module.css'

export type ToastTone = 'info' | 'success' | 'warning' | 'error'

export interface ToastMessage {
  id: string
  title: string
  description?: string
  tone?: ToastTone
  /** Auto-dismiss delay in milliseconds. Use 0 to keep the toast until dismissed. */
  duration?: number
}

export interface ToastContainerProps {
  toasts: readonly ToastMessage[]
  onDismiss: (id: string) => void
  /** Oldest toasts beyond this count are hidden. */
  maxVisible?: number
  className?: string
}

const defaultDuration = 5000

const tonePresentation: Record<ToastTone, { icon: LucideIcon; label: string }> = {
  info: { icon: Info, label: 'Info' },
  success: { icon: CircleCheck, label: 'Success' },
  warning: { icon: AlertTriangle, label: 'Warning' },
  error: { icon: AlertOctagon, label: 'Error' },
}

export function ToastContainer({ toasts, onDismiss, maxVisible = 3, className }: ToastContainerProps) {
  const safeMax = Math.max(1, Math.floor(maxVisible))
  const visible = toasts.slice(-safeMax)
  const classes = className ? `${styles.container} ${className}` : styles.container

  return (
    <section className={classes} aria-label="Notifications">
      <AnimatePresence initial={false}>
        {visible.map((toast) => (
          <ToastCard key={toast.id} toast={toast} onDismiss={onDismiss} />
        ))}
      </AnimatePresence>
    </section>
  )
}

function ToastCard({ toast, onDismiss }: { toast: ToastMessage; onDismiss: (id: string) => void }) {
  const reduceMotion = useReducedMotion()
  const onDismissRef = useRef(onDismiss)
  const tone: ToastTone = toast.tone ?? 'info'
  const presentation = tonePresentation[tone]
  const Icon = presentation.icon
  const duration = toast.duration ?? defaultDuration

  useEffect(() => {
    onDismissRef.current = onDismiss
  }, [onDismiss])

  useEffect(() => {
    if (duration <= 0) return
    const timer = window.setTimeout(() => onDismissRef.current(toast.id), duration)
    return () => window.clearTimeout(timer)
  }, [toast.id, duration])

  return (
    <motion.div
      className={styles.toast}
      role={tone === 'error' ? 'alert' : 'status'}
      aria-atomic="true"
      data-tone={tone}
      layout={!reduceMotion}
      initial={reduceMotion ? false : { opacity: 0, y: 14, scale: 0.97 }}
      animate={{ opacity: 1, y: 0, scale: 1 }}
      exit={reduceMotion ? { opacity: 0 } : { opacity: 0, x: 28, scale: 0.96 }}
      transition={{ duration: reduceMotion ? 0 : 0.2, ease: [0.2, 0.8, 0.2, 1] }}
    >
      <span className={styles.iconWrap} aria-hidden="true">
        <Icon size={17} strokeWidth={2} />
      </span>

      <div className={styles.copy}>
        <p className={styles.title}>
          <span className="sr-only">{presentation.label}: </span>
          {toast.title}
        </p>
        {toast.description ? <p className={styles.description}>{toast.description}</p> : null}
      </div>

      <button
        type="button"
        className={styles.dismiss}
        aria-label={`Dismiss notification: ${toast.title}`}
        onClick={() => onDismiss(toast.id)}
      >
        <X size={16} aria-hidden="true" />
      </button>
    </motion.div>
  )
}
