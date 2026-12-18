import { AlertTriangle, Inbox, LoaderCircle, RefreshCw, type LucideIcon } from 'lucide-react'
import { ActionButton } from '../action-button/ActionButton.tsx'
import styles from './StatePanel.module.css'

export type StatePanelVariant = 'loading' | 'error' | 'empty'

export interface StatePanelProps {
  variant: StatePanelVariant
  title: string
  description?: string
  actionLabel?: string
  onAction?: () => void
  className?: string
}

const variantIcons: Record<StatePanelVariant, LucideIcon> = {
  loading: LoaderCircle,
  error: AlertTriangle,
  empty: Inbox,
}

export function StatePanel({ variant, title, description, actionLabel, onAction, className }: StatePanelProps) {
  const Icon = variantIcons[variant]
  const classes = className ? `${styles.panel} ${className}` : styles.panel
  const isError = variant === 'error'

  return (
    <section
      className={classes}
      data-variant={variant}
      role={isError ? 'alert' : 'status'}
      aria-live={isError ? 'assertive' : 'polite'}
    >
      <span className={styles.iconWrap} aria-hidden="true">
        <Icon className={variant === 'loading' ? styles.spinner : undefined} size={24} strokeWidth={1.9} />
      </span>
      <h2 className={styles.title}>{title}</h2>
      {description ? <p className={styles.description}>{description}</p> : null}
      {actionLabel && onAction ? (
        <div className={styles.action}>
          <ActionButton
            variant="secondary"
            icon={isError ? RefreshCw : undefined}
            onClick={onAction}
          >
            {actionLabel}
          </ActionButton>
        </div>
      ) : null}
    </section>
  )
}
