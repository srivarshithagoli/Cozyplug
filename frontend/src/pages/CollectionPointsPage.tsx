import { useMemo, useState } from 'react'
import { MapPin, Users, Warehouse } from 'lucide-react'
import { ActionButton } from '../components/action-button/ActionButton.tsx'
import { Badge, type BadgeTone } from '../components/badge/Badge.tsx'
import { FilterSelect } from '../components/filter-select/FilterSelect.tsx'
import { SearchField } from '../components/search-field/SearchField.tsx'
import { SlideOverDrawer } from '../components/slide-over-drawer/SlideOverDrawer.tsx'
import { StatCard } from '../components/stat-card/StatCard.tsx'
import { StatePanel } from '../components/state-panel/StatePanel.tsx'
import { sectionCopy } from '../config/navigation.ts'
import { useAsyncData } from '../hooks/useAsyncData.ts'
import { fetchCollectionPoints } from '../services/collectionService.ts'
import { collectionPointStatuses, type CollectionPointStatus } from '../types/collection.ts'
import { formatDateTime } from '../utils/format.ts'
import { collectionPointImage } from '../utils/imagery.ts'
import page from './page.module.css'
import styles from './CollectionPointsPage.module.css'

const statusLabels: Record<CollectionPointStatus, string> = {
  open: 'Open',
  limited: 'Limited',
  closed: 'Closed',
}

const statusTones: Record<CollectionPointStatus, BadgeTone> = {
  open: 'positive',
  limited: 'warning',
  closed: 'neutral',
}

const statusOptions = [
  { value: 'all', label: 'All statuses' },
  ...collectionPointStatuses.map((status) => ({ value: status, label: statusLabels[status] })),
]

export function CollectionPointsPage() {
  const copy = sectionCopy['/collection-points']
  const { data, loading, error, reload } = useAsyncData(fetchCollectionPoints)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('all')
  const [selectedId, setSelectedId] = useState<string | null>(null)

  const points = useMemo(() => data ?? [], [data])

  const filteredPoints = useMemo(() => {
    const query = search.trim().toLowerCase()
    return points.filter((point) => {
      if (statusFilter !== 'all' && point.status !== statusFilter) return false
      if (!query) return true
      const haystack = [
        point.name,
        point.neighborhood,
        point.address,
        point.lead,
        ...point.acceptedItems,
      ]
        .join(' ')
        .toLowerCase()
      return haystack.includes(query)
    })
  }, [points, search, statusFilter])

  const stats = useMemo(() => {
    const openSites = points.filter((point) => point.status === 'open').length
    const activeSites = points.filter((point) => point.status !== 'closed')
    const activeVolunteers = points.reduce((total, point) => total + point.volunteers, 0)
    const averageCapacity =
      activeSites.length > 0
        ? activeSites.reduce((total, point) => total + point.capacityPercent, 0) / activeSites.length
        : 0
    return {
      openSites,
      activeSites: activeSites.length,
      activeVolunteers,
      averageCapacity,
      openShare: points.length ? Math.round((openSites / points.length) * 100) : 0,
    }
  }, [points])

  const selectedPoint = useMemo(
    () => points.find((point) => point.id === selectedId) ?? null,
    [points, selectedId],
  )

  const clearFilters = () => {
    setSearch('')
    setStatusFilter('all')
  }

  return (
    <section className={page.page}>
      <header className={page.header}>
        <h1>{copy.title}</h1>
        <p className={page.lede}>{copy.summary}</p>
      </header>

      {error ? (
        <StatePanel
          variant="error"
          title="Couldn't load collection points"
          description={error}
          actionLabel="Try again"
          onAction={reload}
        />
      ) : (
        <>
          {!loading && data ? (
            <div className={page.statGrid}>
              <StatCard
                icon={MapPin}
                label="Open sites"
                value={stats.openSites}
                accent="forest"
                meter={{ value: stats.openShare, label: 'Share of collection sites open' }}
                context={`${stats.openSites} of ${points.length} sites welcoming drop-offs`}
              />
              <StatCard
                icon={Users}
                label="Active volunteers"
                value={stats.activeVolunteers}
                accent="amber"
                sparkline={[18, 21, 24, 22, 27, 30, stats.activeVolunteers]}
                context={`Staffing ${stats.activeSites} active sites`}
              />
              <StatCard
                icon={Warehouse}
                label="Avg. capacity used"
                value={stats.averageCapacity}
                formatValue={(value) => `${Math.round(value)}%`}
                accent="terracotta"
                meter={{ value: stats.averageCapacity, label: 'Average capacity used across active sites' }}
                context="Healthy range is under 85%"
              />
            </div>
          ) : null}

          <div className={`${page.toolbar} ${page.filterBar}`}>
            <div className={page.toolbarGroup}>
              <SearchField
                value={search}
                onChange={setSearch}
                ariaLabel="Search collection points"
                placeholder="Search sites, neighborhoods, leads…"
              />
              <FilterSelect
                label="Filter by site status"
                value={statusFilter}
                options={statusOptions}
                onChange={setStatusFilter}
              />
            </div>
            {!loading && data ? (
              <p className={page.toolbarNote}>
                {filteredPoints.length} of {points.length} sites
              </p>
            ) : null}
          </div>

          {loading ? (
            <StatePanel
              variant="loading"
              title="Loading collection points…"
              description="Checking site hours, capacity, and volunteer coverage."
            />
          ) : filteredPoints.length === 0 ? (
            <StatePanel
              variant="empty"
              title="No collection points match"
              description="Try a different search term or site status."
              actionLabel="Clear filters"
              onAction={clearFilters}
            />
          ) : (
            <div className={styles.siteGrid}>
              {filteredPoints.map((point) => (
                <article
                  key={point.id}
                  className={styles.siteCard}
                  data-status={point.status}
                >
                  <div className={styles.siteMedia}>
                    <img
                      src={collectionPointImage(point.id)}
                      alt={`${point.name} in ${point.neighborhood}`}
                      loading="lazy"
                    />
                    <span className={styles.statusChip}>
                      <Badge tone={statusTones[point.status]} dot>
                        {statusLabels[point.status]}
                      </Badge>
                    </span>
                  </div>

                  <div className={styles.siteBody}>
                    <div className={styles.siteHead}>
                      <p className={styles.siteMeta}>{point.neighborhood}</p>
                      <h2 className={styles.siteName}>{point.name}</h2>
                    </div>

                    <p className={styles.address}>
                      <MapPin size={14} strokeWidth={1.9} aria-hidden="true" />
                      <span>{point.address}</span>
                    </p>

                    <div className={styles.tags}>
                      {point.acceptedItems.slice(0, 3).map((item) => (
                        <span key={item} className={styles.tag}>
                          {item}
                        </span>
                      ))}
                      {point.acceptedItems.length > 3 ? (
                        <span className={styles.tagMore}>+{point.acceptedItems.length - 3}</span>
                      ) : null}
                    </div>

                    <div className={styles.capacityBlock}>
                      <div className={styles.capacityHeader}>
                        <span className={styles.capacityLabel}>Capacity used</span>
                        <strong className={styles.capacityValue}>{point.capacityPercent}%</strong>
                      </div>
                      <div
                        className={styles.meterWide}
                        role="meter"
                        aria-label={`${point.name} capacity used`}
                        aria-valuemin={0}
                        aria-valuemax={100}
                        aria-valuenow={point.capacityPercent}
                        aria-valuetext={`${point.capacityPercent}% used`}
                      >
                        <span
                          className={styles.meterFill}
                          data-level={capacityLevel(point.capacityPercent)}
                          style={{ width: `${Math.min(100, Math.max(0, point.capacityPercent))}%` }}
                        />
                      </div>
                    </div>

                    <div className={styles.siteFooter}>
                      <span className={styles.volunteers}>
                        <Users size={14} strokeWidth={1.9} aria-hidden="true" />
                        {point.volunteers} on shift · {point.lead}
                      </span>
                      <ActionButton
                        variant="secondary"
                        aria-label={`View details for ${point.name}`}
                        onClick={() => setSelectedId(point.id)}
                      >
                        View site
                      </ActionButton>
                    </div>
                  </div>
                </article>
              ))}
            </div>
          )}
        </>
      )}

      <SlideOverDrawer
        open={Boolean(selectedPoint)}
        onClose={() => setSelectedId(null)}
        title={selectedPoint?.name ?? 'Collection point'}
        description={selectedPoint?.address}
        footer={
          selectedPoint ? (
            <ActionButton variant="secondary" onClick={() => setSelectedId(null)}>
              Close
            </ActionButton>
          ) : undefined
        }
      >
        {selectedPoint ? (
          <div className={styles.detail}>
            <img
              className={styles.detailPhoto}
              src={collectionPointImage(selectedPoint.id)}
              alt={`${selectedPoint.name} in ${selectedPoint.neighborhood}`}
            />
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Status</span>
              <Badge tone={statusTones[selectedPoint.status]} dot>
                {statusLabels[selectedPoint.status]}
              </Badge>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Neighborhood</span>
              <span className={styles.detailValue}>{selectedPoint.neighborhood}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Hours</span>
              <span className={styles.detailValue}>{selectedPoint.hours}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Site lead</span>
              <span className={styles.detailValue}>{selectedPoint.lead}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Volunteers on shift</span>
              <span className={styles.detailValue}>{selectedPoint.volunteers}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Last intake</span>
              <span className={styles.detailValue}>{formatDateTime(selectedPoint.lastIntake)}</span>
            </div>
            <div className={styles.detailBlock}>
              <span className={styles.detailLabel}>Accepted items</span>
              <div className={styles.tags}>
                {selectedPoint.acceptedItems.map((item) => (
                  <span key={item} className={styles.tag}>
                    {item}
                  </span>
                ))}
              </div>
            </div>
            <div className={styles.detailBlock}>
              <div className={styles.capacityHeader}>
                <span className={styles.detailLabel}>Storage capacity used</span>
                <span className={styles.detailValue}>{selectedPoint.capacityPercent}%</span>
              </div>
              <CapacityMeter
                value={selectedPoint.capacityPercent}
                label={`${selectedPoint.name} capacity used`}
              />
            </div>
          </div>
        ) : null}
      </SlideOverDrawer>
    </section>
  )
}

function capacityLevel(value: number): 'high' | 'medium' | 'low' {
  return value >= 85 ? 'high' : value >= 65 ? 'medium' : 'low'
}

function CapacityMeter({ value, label }: { value: number; label: string }) {
  const level = capacityLevel(value)
  const width = `${Math.min(100, Math.max(0, value))}%`

  return (
    <div className={styles.capacityCell}>
      <div
        className={styles.meter}
        role="meter"
        aria-label={label}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={value}
        aria-valuetext={`${value}% used`}
      >
        <span className={styles.meterFill} data-level={level} style={{ width }} />
      </div>
      <span className={styles.capacityValue}>{value}%</span>
    </div>
  )
}
