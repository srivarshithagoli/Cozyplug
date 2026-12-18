import { useState, type DragEvent } from 'react'
import { GripVertical, MapPin, Package } from 'lucide-react'
import { ALLOCATION_DRAG_MIME, type AllocationCondition, type AllocationItem } from '../../types/allocation.ts'
import { allocationImage } from '../../utils/imagery.ts'
import styles from './AllocationCard.module.css'

export interface AllocationCardProps {
  allocation: AllocationItem
  draggable?: boolean
  selected?: boolean
  dragHint?: string
  onDragStart?: (allocation: AllocationItem, event: DragEvent<HTMLElement>) => void
  onDragEnd?: (allocation: AllocationItem, event: DragEvent<HTMLElement>) => void
  onSelect?: (allocation: AllocationItem) => void
  className?: string
}

const conditionLabels: Record<AllocationCondition, string> = {
  new: 'New',
  'gently-used': 'Gently used',
  good: 'Good',
  fair: 'Fair',
}

const numberFormat = new Intl.NumberFormat('en-US')

export function AllocationCard({
  allocation,
  draggable = true,
  selected = false,
  dragHint = 'Drag to assign',
  onDragStart,
  onDragEnd,
  onSelect,
  className,
}: AllocationCardProps) {
  const [isDragging, setIsDragging] = useState(false)
  const score = clampScore(allocation.distanceScore)
  const conditionLabel = conditionLabels[allocation.condition]
  const unitLabel = allocation.unit ?? (allocation.quantity === 1 ? 'item' : 'items')
  const classes = className ? `${styles.card} ${className}` : styles.card
  const imageAlt = allocation.name ? `${allocation.name} donation lot` : `${allocation.sku} donation lot`

  const handleDragStart = (event: DragEvent<HTMLElement>) => {
    event.dataTransfer.effectAllowed = 'move'
    event.dataTransfer.setData(
      ALLOCATION_DRAG_MIME,
      JSON.stringify({ id: allocation.id, sku: allocation.sku, quantity: allocation.quantity }),
    )
    event.dataTransfer.setData('text/plain', allocation.sku)
    setIsDragging(true)
    onDragStart?.(allocation, event)
  }

  const handleDragEnd = (event: DragEvent<HTMLElement>) => {
    setIsDragging(false)
    onDragEnd?.(allocation, event)
  }

  return (
    <article
      className={classes}
      draggable={draggable}
      data-draggable={draggable ? 'true' : undefined}
      data-dragging={isDragging ? 'true' : undefined}
      data-selected={selected ? 'true' : undefined}
      data-condition={allocation.condition}
      onDragStart={draggable ? handleDragStart : undefined}
      onDragEnd={draggable ? handleDragEnd : undefined}
    >
      <div className={styles.summary}>
        <div className={styles.media}>
          <img src={allocationImage(allocation)} alt={imageAlt} loading="lazy" draggable={false} />
          {draggable ? (
            <span className={styles.grip} aria-hidden="true">
              <GripVertical size={15} strokeWidth={2.2} />
            </span>
          ) : null}
        </div>

        <div className={styles.identity}>
          <header className={styles.top}>
            <div className={styles.skuBlock}>
              <p className={styles.skuLabel}>Donation SKU</p>
              <p className={styles.sku}>{allocation.sku}</p>
            </div>
            <span className={styles.condition}>{conditionLabel}</span>
          </header>

          {allocation.name ? <h3 className={styles.name}>{allocation.name}</h3> : null}
        </div>
      </div>

      <dl className={styles.meta}>
        <div className={styles.stat}>
          <dt className={styles.statLabel}>
            <Package size={14} strokeWidth={1.9} aria-hidden="true" />
            Quantity
          </dt>
          <dd className={styles.statValue}>
            {numberFormat.format(allocation.quantity)} {unitLabel}
          </dd>
        </div>

        <div className={styles.stat}>
          <dt className={styles.statLabel}>
            <MapPin size={14} strokeWidth={1.9} aria-hidden="true" />
            Distance score
          </dt>
          <dd className={styles.statValue}>
            {score}
            <span className={styles.scoreMax}> / 100</span>
          </dd>
          <div
            className={styles.meter}
            role="meter"
            aria-label="Distance score"
            aria-valuemin={0}
            aria-valuemax={100}
            aria-valuenow={score}
            aria-valuetext={`${score} out of 100`}
          >
            <span className={styles.meterFill} data-tone={scoreTone(score)} style={{ width: `${score}%` }} />
          </div>
        </div>
      </dl>

      {draggable || onSelect ? (
        <footer className={styles.footer}>
          {draggable ? <p className={styles.dragHint}>{dragHint}</p> : <span />}
          {onSelect ? (
            <button
              type="button"
              className={styles.selectButton}
              aria-label={`Select ${allocation.sku}`}
              aria-pressed={selected}
              onClick={() => onSelect(allocation)}
            >
              {selected ? 'Selected' : 'Select'}
            </button>
          ) : null}
        </footer>
      ) : null}
    </article>
  )
}

function clampScore(value: number): number {
  if (!Number.isFinite(value)) return 0
  return Math.min(100, Math.max(0, Math.round(value)))
}

function scoreTone(score: number): 'strong' | 'fair' | 'low' {
  if (score >= 80) return 'strong'
  if (score >= 60) return 'fair'
  return 'low'
}
