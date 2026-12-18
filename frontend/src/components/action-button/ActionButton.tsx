import type { ButtonHTMLAttributes, ReactNode } from 'react'
import { LoaderCircle, type LucideIcon } from 'lucide-react'
import styles from './ActionButton.module.css'

export type ActionButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger'

export interface ActionButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ActionButtonVariant
  loading?: boolean
  icon?: LucideIcon
  children?: ReactNode
}

export function ActionButton({
  variant = 'primary',
  loading = false,
  disabled = false,
  icon: Icon,
  children,
  className,
  type = 'button',
  ...rest
}: ActionButtonProps) {
  const classes = className ? `${styles.button} ${className}` : styles.button

  return (
    <button
      {...rest}
      type={type}
      className={classes}
      data-variant={variant}
      data-loading={loading ? 'true' : undefined}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
    >
      {loading ? (
        <LoaderCircle className={styles.spinner} size={16} strokeWidth={2.25} aria-hidden="true" />
      ) : Icon ? (
        <Icon size={16} strokeWidth={1.9} aria-hidden="true" />
      ) : null}
      {children ? <span className={styles.label}>{children}</span> : null}
    </button>
  )
}
