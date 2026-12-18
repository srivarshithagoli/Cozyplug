import type { RequestStatus } from '../../types/status.ts'
import styles from './StatusBadge.module.css'

export interface StatusBadgeProps {
  status: RequestStatus
}

const statusLabels: Record<RequestStatus, string> = {
  critical: 'Urgent need',
  high: 'High need',
  open: 'Open',
  'in-transit': 'In Transit',
  fulfilled: 'Fulfilled',
}

export function StatusBadge({ status }: StatusBadgeProps) {
  return (
    <span className={styles.badge} data-status={status}>
      <span className={styles.dot} aria-hidden="true" />
      {statusLabels[status]}
    </span>
  )
}
