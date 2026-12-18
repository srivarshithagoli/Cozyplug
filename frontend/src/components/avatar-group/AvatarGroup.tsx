import { useState } from 'react'
import styles from './AvatarGroup.module.css'

export interface AvatarUser {
  id: string
  name: string
  initials?: string
  imageUrl?: string
}

export interface AvatarGroupProps {
  users: readonly AvatarUser[]
  max?: number
  size?: 'sm' | 'md' | 'lg'
  className?: string
}

export function AvatarGroup({ users, max = 4, size = 'md', className }: AvatarGroupProps) {
  if (users.length === 0) return null

  const safeMax = Math.max(1, max)
  const overflowCount = Math.max(0, users.length - safeMax)
  const groupLabel = `${users.length} ${users.length === 1 ? 'person' : 'people'}: ${users
    .map((user) => user.name)
    .join(', ')}`
  const classes = className ? `${styles.group} ${className}` : styles.group

  return (
    <div
      className={classes}
      data-size={size}
      role="group"
      aria-label={groupLabel}
      tabIndex={overflowCount > 0 ? 0 : undefined}
    >
      <div className={styles.stack}>
        {users.map((user, index) => (
          <span
            key={user.id}
            className={styles.item}
            data-extra={index >= safeMax ? 'true' : undefined}
            title={user.name}
            aria-hidden="true"
          >
            <AvatarBadge user={user} />
          </span>
        ))}
      </div>
      {overflowCount > 0 ? (
        <span className={styles.count} aria-hidden="true">
          +{overflowCount}
        </span>
      ) : null}
    </div>
  )
}

function AvatarBadge({ user }: { user: AvatarUser }) {
  const [imageFailed, setImageFailed] = useState(false)
  const showImage = Boolean(user.imageUrl) && !imageFailed
  const initials = (user.initials ?? deriveInitials(user.name)).slice(0, 2)

  return (
    <span className={styles.avatar}>
      {showImage ? (
        <img
          className={styles.image}
          src={user.imageUrl}
          alt=""
          draggable={false}
          onError={() => setImageFailed(true)}
        />
      ) : (
        initials
      )}
    </span>
  )
}

function deriveInitials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return '?'
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase()
}
