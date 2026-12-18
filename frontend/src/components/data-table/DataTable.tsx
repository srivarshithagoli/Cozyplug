import { useMemo, useState, type CSSProperties, type ReactNode } from 'react'
import { ArrowDown, ArrowUp, ArrowUpDown, ChevronLeft, ChevronRight, Inbox, LoaderCircle } from 'lucide-react'
import { ActionButton } from '../action-button/ActionButton.tsx'
import styles from './DataTable.module.css'

export type SortDirection = 'asc' | 'desc'

export interface DataTableSort {
  columnId: string
  direction: SortDirection
}

export type SortableValue = string | number | boolean | Date | null | undefined

export interface DataTableColumn<T> {
  id: string
  header: ReactNode
  cell: (row: T) => ReactNode
  sortValue?: (row: T) => SortableValue
  sortable?: boolean
  align?: 'left' | 'center' | 'right'
  width?: string
}

export interface DataTableProps<T> {
  columns: readonly DataTableColumn<T>[]
  rows: readonly T[]
  getRowId: (row: T) => string
  caption?: string
  ariaLabel?: string
  pageSize?: number
  initialSort?: DataTableSort
  loading?: boolean
  emptyTitle?: string
  emptyDescription?: string
  emptyAction?: ReactNode
  maxHeight?: string
  className?: string
}

const numberFormat = new Intl.NumberFormat('en-US')

export function DataTable<T>({
  columns,
  rows,
  getRowId,
  caption,
  ariaLabel,
  pageSize = 8,
  initialSort,
  loading = false,
  emptyTitle = 'Nothing to show yet',
  emptyDescription,
  emptyAction,
  maxHeight = '520px',
  className,
}: DataTableProps<T>) {
  const [sort, setSort] = useState<DataTableSort | null>(initialSort ?? null)
  const [page, setPage] = useState(1)
  const safePageSize = Math.max(1, pageSize)

  const sortedRows = useMemo(() => {
    if (!sort) return rows
    const column = columns.find((candidate) => candidate.id === sort.columnId)
    const accessor = column?.sortValue
    if (!accessor) return rows

    const direction = sort.direction === 'asc' ? 1 : -1
    return [...rows].sort((left, right) => compareValues(accessor(left), accessor(right)) * direction)
  }, [rows, columns, sort])

  const total = sortedRows.length
  const pageCount = Math.max(1, Math.ceil(total / safePageSize))
  const currentPage = Math.min(page, pageCount)
  const startIndex = (currentPage - 1) * safePageSize
  const visibleRows = sortedRows.slice(startIndex, startIndex + safePageSize)
  const showingFrom = total === 0 ? 0 : startIndex + 1
  const showingTo = Math.min(startIndex + safePageSize, total)
  const columnCount = columns.length

  const handleSort = (columnId: string) => {
    setSort((current) => {
      if (current?.columnId !== columnId) return { columnId, direction: 'asc' }
      return { columnId, direction: current.direction === 'asc' ? 'desc' : 'asc' }
    })
    setPage(1)
  }

  const wrapperClass = className ? `${styles.wrapper} ${className}` : styles.wrapper
  const scrollStyle = { maxHeight } satisfies CSSProperties

  return (
    <div className={wrapperClass}>
      <div className={styles.scroll} style={scrollStyle}>
        <table className={styles.table} aria-label={ariaLabel}>
          {caption ? <caption className="sr-only">{caption}</caption> : null}
          <thead>
            <tr>
              {columns.map((column) => {
                const align = column.align ?? 'left'
                const canSort = Boolean(column.sortValue) && column.sortable !== false
                const activeDirection = sort?.columnId === column.id ? sort.direction : null
                const ariaSort = canSort
                  ? activeDirection === 'asc'
                    ? 'ascending'
                    : activeDirection === 'desc'
                      ? 'descending'
                      : 'none'
                  : undefined

                return (
                  <th
                    key={column.id}
                    scope="col"
                    data-align={align}
                    aria-sort={ariaSort}
                    style={column.width ? { width: column.width } : undefined}
                  >
                    {canSort ? (
                      <button
                        type="button"
                        className={styles.sortButton}
                        data-active={activeDirection ? 'true' : undefined}
                        onClick={() => handleSort(column.id)}
                      >
                        <span>{column.header}</span>
                        <SortIcon direction={activeDirection} />
                      </button>
                    ) : (
                      <span className={styles.headerLabel}>{column.header}</span>
                    )}
                  </th>
                )
              })}
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr>
                <td colSpan={columnCount} className={styles.stateCell}>
                  <div className={styles.state} role="status">
                    <LoaderCircle className={styles.spinner} size={22} aria-hidden="true" />
                    <span className={styles.stateTitle}>Loading…</span>
                  </div>
                </td>
              </tr>
            ) : visibleRows.length === 0 ? (
              <tr>
                <td colSpan={columnCount} className={styles.stateCell}>
                  <div className={styles.state}>
                    <span className={styles.stateIcon} aria-hidden="true">
                      <Inbox size={24} strokeWidth={1.75} />
                    </span>
                    <p className={styles.stateTitle}>{emptyTitle}</p>
                    {emptyDescription ? <p className={styles.stateDescription}>{emptyDescription}</p> : null}
                    {emptyAction ? <div className={styles.stateAction}>{emptyAction}</div> : null}
                  </div>
                </td>
              </tr>
            ) : (
              visibleRows.map((row) => (
                <tr key={getRowId(row)} className={styles.dataRow}>
                  {columns.map((column) => (
                    <td key={column.id} data-align={column.align ?? 'left'}>
                      {column.cell(row)}
                    </td>
                  ))}
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {!loading && total > 0 ? (
        <div className={styles.footer}>
          <p className={styles.range} aria-live="polite">
            Showing {numberFormat.format(showingFrom)}–{numberFormat.format(showingTo)} of{' '}
            {numberFormat.format(total)}
          </p>
          <div className={styles.controls}>
            <ActionButton
              variant="secondary"
              icon={ChevronLeft}
              aria-label="Previous page"
              disabled={currentPage <= 1}
              onClick={() => setPage(Math.max(1, currentPage - 1))}
            />
            <span className={styles.pageIndicator} aria-hidden="true">
              {currentPage} / {pageCount}
            </span>
            <ActionButton
              variant="secondary"
              icon={ChevronRight}
              aria-label="Next page"
              disabled={currentPage >= pageCount}
              onClick={() => setPage(Math.min(pageCount, currentPage + 1))}
            />
          </div>
        </div>
      ) : null}
    </div>
  )
}

function SortIcon({ direction }: { direction: SortDirection | null }) {
  if (direction === 'asc') return <ArrowUp size={14} strokeWidth={2.25} aria-hidden="true" />
  if (direction === 'desc') return <ArrowDown size={14} strokeWidth={2.25} aria-hidden="true" />
  return <ArrowUpDown size={14} strokeWidth={2} aria-hidden="true" />
}

function compareValues(left: SortableValue, right: SortableValue): number {
  if (left === right) return 0
  if (left === null || left === undefined) return 1
  if (right === null || right === undefined) return -1

  if (left instanceof Date && right instanceof Date) return left.getTime() - right.getTime()
  if (typeof left === 'number' && typeof right === 'number') return left - right
  if (typeof left === 'boolean' && typeof right === 'boolean') return Number(left) - Number(right)

  return String(left).localeCompare(String(right), undefined, { numeric: true, sensitivity: 'base' })
}
