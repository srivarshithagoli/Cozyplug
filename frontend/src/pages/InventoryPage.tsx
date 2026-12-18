import { useMemo, useState } from 'react'
import {
  AlertTriangle,
  ChevronLeft,
  ChevronRight,
  Clock,
  MapPin,
  Package,
  Warehouse,
} from 'lucide-react'
import { ActionButton } from '../components/action-button/ActionButton.tsx'
import { Badge, type BadgeTone } from '../components/badge/Badge.tsx'
import { FilterSelect } from '../components/filter-select/FilterSelect.tsx'
import { SearchField } from '../components/search-field/SearchField.tsx'
import { SlideOverDrawer } from '../components/slide-over-drawer/SlideOverDrawer.tsx'
import { StatCard } from '../components/stat-card/StatCard.tsx'
import { StatePanel } from '../components/state-panel/StatePanel.tsx'
import { sectionCopy } from '../config/navigation.ts'
import { useAsyncData } from '../hooks/useAsyncData.ts'
import { useToast } from '../hooks/useToast.ts'
import { fetchInventoryItems, setInventoryReservation } from '../services/inventoryService.ts'
import { allocationConditions, type AllocationCondition } from '../types/allocation.ts'
import {
  inventoryCategories,
  inventoryStatuses,
  type InventoryItem,
  type InventoryStatus,
} from '../types/inventory.ts'
import { errorMessage } from '../utils/errors.ts'
import { formatNumber, formatShortDate } from '../utils/format.ts'
import { inventoryImage } from '../utils/imagery.ts'
import page from './page.module.css'
import styles from './InventoryPage.module.css'

const conditionLabels: Record<AllocationCondition, string> = {
  new: 'New',
  'gently-used': 'Gently used',
  good: 'Good',
  fair: 'Fair',
}

const conditionTones: Record<AllocationCondition, BadgeTone> = {
  new: 'positive',
  'gently-used': 'info',
  good: 'neutral',
  fair: 'warning',
}

const statusLabels: Record<InventoryStatus, string> = {
  available: 'Available',
  reserved: 'Reserved',
  low: 'Low stock',
}

const statusTones: Record<InventoryStatus, BadgeTone> = {
  available: 'positive',
  reserved: 'transit',
  low: 'negative',
}

const categoryOptions = [
  { value: 'all', label: 'All categories' },
  ...inventoryCategories.map((category) => ({ value: category, label: category })),
]

const conditionOptions = [
  { value: 'all', label: 'All conditions' },
  ...allocationConditions.map((condition) => ({ value: condition, label: conditionLabels[condition] })),
]

const statusOptions = [
  { value: 'all', label: 'All statuses' },
  ...inventoryStatuses.map((status) => ({ value: status, label: statusLabels[status] })),
]

type InventorySort = 'received-desc' | 'name-asc' | 'quantity-desc' | 'quantity-asc'

const sortOptions: readonly { value: InventorySort; label: string }[] = [
  { value: 'received-desc', label: 'Newest first' },
  { value: 'name-asc', label: 'Name A–Z' },
  { value: 'quantity-desc', label: 'Quantity high–low' },
  { value: 'quantity-asc', label: 'Quantity low–high' },
]

const PAGE_SIZE = 8

export function InventoryPage() {
  const copy = sectionCopy['/inventory']
  const toast = useToast()
  const { data, loading, error, reload } = useAsyncData(fetchInventoryItems)
  const [search, setSearch] = useState('')
  const [categoryFilter, setCategoryFilter] = useState('all')
  const [conditionFilter, setConditionFilter] = useState('all')
  const [statusFilter, setStatusFilter] = useState('all')
  const [sortBy, setSortBy] = useState<InventorySort>('received-desc')
  const [pageNumber, setPageNumber] = useState(1)
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [statusOverrides, setStatusOverrides] = useState<Partial<Record<string, InventoryStatus>>>({})
  const [pendingId, setPendingId] = useState<string | null>(null)

  const items = useMemo(
    () =>
      (data ?? []).map((item) => {
        const override = statusOverrides[item.id]
        return override ? { ...item, status: override } : item
      }),
    [data, statusOverrides],
  )

  const filteredItems = useMemo(() => {
    const query = search.trim().toLowerCase()
    return items.filter((item) => {
      if (categoryFilter !== 'all' && item.category !== categoryFilter) return false
      if (conditionFilter !== 'all' && item.condition !== conditionFilter) return false
      if (statusFilter !== 'all' && item.status !== statusFilter) return false
      if (!query) return true
      return [item.sku, item.name, item.location, item.category].join(' ').toLowerCase().includes(query)
    })
  }, [items, search, categoryFilter, conditionFilter, statusFilter])

  const sortedItems = useMemo(() => {
    const sorted = [...filteredItems]
    switch (sortBy) {
      case 'name-asc':
        sorted.sort((left, right) => left.name.localeCompare(right.name))
        break
      case 'quantity-desc':
        sorted.sort((left, right) => right.quantity - left.quantity)
        break
      case 'quantity-asc':
        sorted.sort((left, right) => left.quantity - right.quantity)
        break
      default:
        sorted.sort(
          (left, right) =>
            new Date(right.receivedAt).getTime() - new Date(left.receivedAt).getTime(),
        )
    }
    return sorted
  }, [filteredItems, sortBy])

  const stats = useMemo(() => {
    const totalLots = items.length
    const available = items.filter((item) => item.status === 'available').length
    const low = items.filter((item) => item.status === 'low').length
    const reserved = items.filter((item) => item.status === 'reserved').length
    const share = (count: number) => (totalLots ? Math.round((count / totalLots) * 100) : 0)
    return {
      units: items.reduce((total, item) => total + item.quantity, 0),
      totalLots,
      available,
      low,
      reserved,
      availableShare: share(available),
      lowShare: share(low),
      reservedShare: share(reserved),
    }
  }, [items])

  const selectedItem = useMemo(
    () => items.find((item) => item.id === selectedId) ?? null,
    [items, selectedId],
  )

  const pageCount = Math.max(1, Math.ceil(sortedItems.length / PAGE_SIZE))
  const currentPage = Math.min(pageNumber, pageCount)
  const startIndex = (currentPage - 1) * PAGE_SIZE
  const visibleItems = sortedItems.slice(startIndex, startIndex + PAGE_SIZE)
  const showingFrom = sortedItems.length === 0 ? 0 : startIndex + 1
  const showingTo = Math.min(startIndex + PAGE_SIZE, sortedItems.length)

  const clearFilters = () => {
    setSearch('')
    setCategoryFilter('all')
    setConditionFilter('all')
    setStatusFilter('all')
    setSortBy('received-desc')
    setPageNumber(1)
  }

  const handleReservation = async (item: InventoryItem) => {
    setPendingId(item.id)
    try {
      const shouldReserve = item.status !== 'reserved'
      const nextStatus = await setInventoryReservation(item.id, shouldReserve)
      setStatusOverrides((previous) => ({ ...previous, [item.id]: nextStatus }))
      toast.success(
        shouldReserve ? 'Item reserved' : 'Reservation released',
        `${item.sku} · ${item.name}`,
      )
    } catch (reservationError) {
      toast.error('Could not update reservation', errorMessage(reservationError))
    } finally {
      setPendingId(null)
    }
  }

  const actionBusy = pendingId === selectedItem?.id

  return (
    <section className={page.page}>
      <header className={page.header}>
        <h1>{copy.title}</h1>
        <p className={page.lede}>{copy.summary}</p>
      </header>

      {error ? (
        <StatePanel
          variant="error"
          title="Couldn't load inventory"
          description={error}
          actionLabel="Try again"
          onAction={reload}
        />
      ) : (
        <>
          {!loading && data ? (
            <div className={page.statGrid}>
              <StatCard
                icon={Package}
                label="Units on hand"
                value={stats.units}
                accent="forest"
                sparkline={[780, 860, 920, 880, 980, 1040, 1098, stats.units]}
                context={`${stats.totalLots} lots tracked`}
              />
              <StatCard
                icon={Warehouse}
                label="Available SKUs"
                value={stats.available}
                accent="forest"
                meter={{ value: stats.availableShare, label: 'Share of lots available' }}
                context={`${stats.availableShare}% ready to match`}
              />
              <StatCard
                icon={AlertTriangle}
                label="Low stock"
                value={stats.low}
                accent="terracotta"
                meter={{ value: stats.lowShare, label: 'Share of lots with low stock' }}
                context="Needs a restock"
              />
              <StatCard
                icon={Clock}
                label="Reserved"
                value={stats.reserved}
                accent="amber"
                meter={{ value: stats.reservedShare, label: 'Share of lots reserved' }}
                context="Held for shelters"
              />
            </div>
          ) : null}

          <div className={`${page.toolbar} ${page.filterBar}`}>
            <div className={page.toolbarGroup}>
              <SearchField
                value={search}
                onChange={(value) => {
                  setSearch(value)
                  setPageNumber(1)
                }}
                ariaLabel="Search inventory"
                placeholder="Search SKU, item, or location…"
              />
              <FilterSelect
                label="Filter by category"
                value={categoryFilter}
                options={categoryOptions}
                onChange={(value) => {
                  setCategoryFilter(value)
                  setPageNumber(1)
                }}
              />
              <FilterSelect
                label="Filter by condition"
                value={conditionFilter}
                options={conditionOptions}
                onChange={(value) => {
                  setConditionFilter(value)
                  setPageNumber(1)
                }}
              />
              <FilterSelect
                label="Filter by stock status"
                value={statusFilter}
                options={statusOptions}
                onChange={(value) => {
                  setStatusFilter(value)
                  setPageNumber(1)
                }}
              />
              <FilterSelect
                label="Sort inventory"
                value={sortBy}
                options={sortOptions}
                onChange={(value) => {
                  setSortBy(value as InventorySort)
                  setPageNumber(1)
                }}
              />
            </div>
            {!loading && data ? (
              <p className={page.toolbarNote}>
                {filteredItems.length} of {items.length} lots
              </p>
            ) : null}
          </div>

          {loading ? (
            <StatePanel
              variant="loading"
              title="Loading inventory…"
              description="Fetching sorted donation lots and current stock levels."
            />
          ) : sortedItems.length === 0 ? (
            <StatePanel
              variant="empty"
              title="No inventory lots match"
              description="Try adjusting the search, category, condition, or stock status."
              actionLabel="Clear filters"
              onAction={clearFilters}
            />
          ) : (
            <>
              <div className={styles.grid}>
                {visibleItems.map((item) => (
                  <article key={item.id} className={styles.card}>
                    <div className={styles.media}>
                      <img
                        src={inventoryImage(item)}
                        alt={`${item.name} sorted for the winter drive`}
                        loading="lazy"
                      />
                      <span className={styles.statusChip}>
                        <Badge tone={statusTones[item.status]} dot>
                          {statusLabels[item.status]}
                        </Badge>
                      </span>
                      <span className={styles.categoryChip}>{item.category}</span>
                    </div>
                    <div className={styles.cardBody}>
                      <div className={styles.cardHead}>
                        <div className={styles.cardIdentity}>
                          <p className={styles.sku}>{item.sku}</p>
                          <h2 className={styles.cardTitle}>{item.name}</h2>
                        </div>
                        <Badge tone={conditionTones[item.condition]}>
                          {conditionLabels[item.condition]}
                        </Badge>
                      </div>

                      <p className={styles.location}>
                        <MapPin size={14} strokeWidth={1.9} aria-hidden="true" />
                        <span>{item.location}</span>
                      </p>

                      <div className={styles.cardFooter}>
                        <div className={styles.metrics}>
                          <div className={styles.metric}>
                            <span>Quantity</span>
                            <strong>{formatNumber(item.quantity)}</strong>
                          </div>
                          <div className={styles.metric}>
                            <span>Received</span>
                            <strong>{formatShortDate(item.receivedAt)}</strong>
                          </div>
                        </div>
                        <ActionButton
                          variant="secondary"
                          aria-label={`View details for ${item.sku}`}
                          onClick={() => setSelectedId(item.id)}
                        >
                          View lot
                        </ActionButton>
                      </div>
                    </div>
                  </article>
                ))}
              </div>

              {sortedItems.length > PAGE_SIZE ? (
                <div className={styles.pager}>
                  <p className={styles.pagerNote} aria-live="polite">
                    Showing {formatNumber(showingFrom)}–{formatNumber(showingTo)} of{' '}
                    {formatNumber(sortedItems.length)} lots
                  </p>
                  <div className={styles.pagerControls}>
                    <ActionButton
                      variant="secondary"
                      icon={ChevronLeft}
                      aria-label="Previous page"
                      disabled={currentPage <= 1}
                      onClick={() => setPageNumber(Math.max(1, currentPage - 1))}
                    />
                    <span className={styles.pageIndicator} aria-hidden="true">
                      {currentPage} / {pageCount}
                    </span>
                    <ActionButton
                      variant="secondary"
                      icon={ChevronRight}
                      aria-label="Next page"
                      disabled={currentPage >= pageCount}
                      onClick={() => setPageNumber(Math.min(pageCount, currentPage + 1))}
                    />
                  </div>
                </div>
              ) : null}
            </>
          )}
        </>
      )}

      <SlideOverDrawer
        open={Boolean(selectedItem)}
        onClose={() => setSelectedId(null)}
        title={selectedItem?.name ?? 'Inventory lot'}
        description={selectedItem ? `${selectedItem.sku} · ${selectedItem.location}` : undefined}
        footer={
          selectedItem ? (
            <>
              <ActionButton variant="secondary" onClick={() => setSelectedId(null)}>
                Close
              </ActionButton>
              <ActionButton
                variant={selectedItem.status === 'reserved' ? 'secondary' : 'primary'}
                loading={actionBusy}
                disabled={pendingId !== null && !actionBusy}
                onClick={() => void handleReservation(selectedItem)}
              >
                {selectedItem.status === 'reserved' ? 'Release item' : 'Reserve item'}
              </ActionButton>
            </>
          ) : undefined
        }
      >
        {selectedItem ? (
          <div className={styles.detail}>
            <img
              className={styles.detailPhoto}
              src={inventoryImage(selectedItem)}
              alt={`${selectedItem.name} sorted for the winter drive`}
            />
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>SKU</span>
              <span className={styles.detailValue}>
                <span className={styles.sku}>{selectedItem.sku}</span>
              </span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Status</span>
              <Badge tone={statusTones[selectedItem.status]} dot>
                {statusLabels[selectedItem.status]}
              </Badge>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Category</span>
              <span className={styles.detailValue}>{selectedItem.category}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Quantity</span>
              <span className={styles.detailValue}>{formatNumber(selectedItem.quantity)} units</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Condition</span>
              <Badge tone={conditionTones[selectedItem.condition]}>
                {conditionLabels[selectedItem.condition]}
              </Badge>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Stored at</span>
              <span className={styles.detailValue}>{selectedItem.location}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Received</span>
              <span className={styles.detailValue}>{formatShortDate(selectedItem.receivedAt)}</span>
            </div>
          </div>
        ) : null}
      </SlideOverDrawer>
    </section>
  )
}
