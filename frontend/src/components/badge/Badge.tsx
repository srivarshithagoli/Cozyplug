import type { ReactNode } from 'react'
import styles from './Badge.module.css'

export type BadgeTone = 'positive' | 'negative' | 'warning' | 'info' | 'transit' | 'accent' | 'neutral'

export interface BadgeProps {
  tone?: BadgeTone
  dot?: boolean
  className?: string
  children: ReactNode
}

export function Badge({ tone = 'neutral', dot = false, className, children }: BadgeProps) {
  const classes = className ? `${styles.badge} ${className}` : styles.badge

  return (
    <span className={classes} data-tone={tone}>
      {dot ? <span className={styles.dot} aria-hidden="true" /> : null}
      {children}
    </span>
  )
}
