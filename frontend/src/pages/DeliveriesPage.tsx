import { useMemo, useState } from 'react'
import { AlertTriangle, CircleCheck, Package, Truck } from 'lucide-react'
import { ActionButton } from '../components/action-button/ActionButton.tsx'
import { AvatarGroup } from '../components/avatar-group/AvatarGroup.tsx'
import { Badge, type BadgeTone } from '../components/badge/Badge.tsx'
import { DataTable, type DataTableColumn, type DataTableSort } from '../components/data-table/DataTable.tsx'
import { FilterSelect } from '../components/filter-select/FilterSelect.tsx'
import { SearchField } from '../components/search-field/SearchField.tsx'
import { SlideOverDrawer } from '../components/slide-over-drawer/SlideOverDrawer.tsx'
import { StatCard } from '../components/stat-card/StatCard.tsx'
import { StatePanel } from '../components/state-panel/StatePanel.tsx'
import { sectionCopy } from '../config/navigation.ts'
import { useAsyncData } from '../hooks/useAsyncData.ts'
import { useToast } from '../hooks/useToast.ts'
import { fetchDeliveries, updateDeliveryStatus } from '../services/deliveryService.ts'
import {
  deliveryStatuses,
  type Delivery,
  type DeliveryStatus,
} from '../types/delivery.ts'
import { errorMessage } from '../utils/errors.ts'
import { formatDateTime, formatNumber } from '../utils/format.ts'
import page from './page.module.css'
import styles from './DeliveriesPage.module.css'

const statusLabels: Record<DeliveryStatus, string> = {
  staged: 'Staged',
  'in-transit': 'In transit',
  delivered: 'Delivered',
  delayed: 'Delayed',
}

const statusTones: Record<DeliveryStatus, BadgeTone> = {
  staged: 'info',
  'in-transit': 'transit',
  delivered: 'positive',
  delayed: 'negative',
}

const statusOptions = [
  { value: 'all', label: 'All statuses' },
  ...deliveryStatuses.map((status) => ({ value: status, label: statusLabels[status] })),
]

const initialSort: DataTableSort = { columnId: 'scheduledAt', direction: 'asc' }

interface DeliveryAction {
  label: string
  nextStatus: DeliveryStatus
}

function nextDeliveryAction(status: DeliveryStatus): DeliveryAction | null {
  if (status === 'staged') return { label: 'Dispatch run', nextStatus: 'in-transit' }
  if (status === 'in-transit') return { label: 'Mark delivered', nextStatus: 'delivered' }
  if (status === 'delayed') return { label: 'Resume run', nextStatus: 'in-transit' }
  return null
}

export function DeliveriesPage() {
  const copy = sectionCopy['/deliveries']
  const toast = useToast()
  const { data, loading, error, reload } = useAsyncData(fetchDeliveries)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('all')
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [statusOverrides, setStatusOverrides] = useState<Partial<Record<string, DeliveryStatus>>>({})
  const [pendingStatus, setPendingStatus] = useState<DeliveryStatus | null>(null)

  const deliveries = useMemo(
    () =>
      (data ?? []).map((delivery) => {
        const override = statusOverrides[delivery.id]
        return override ? { ...delivery, status: override } : delivery
      }),
    [data, statusOverrides],
  )

  const filteredDeliveries = useMemo(() => {
    const query = search.trim().toLowerCase()
    return deliveries.filter((delivery) => {
      if (statusFilter !== 'all' && delivery.status !== statusFilter) return false
      if (!query) return true
      const crewNames = delivery.crew.map((member) => member.name).join(' ')
      return [
        delivery.reference,
        delivery.origin,
        delivery.destination,
        delivery.itemSummary,
        delivery.vehicle,
        crewNames,
      ]
        .join(' ')
        .toLowerCase()
        .includes(query)
    })
  }, [deliveries, search, statusFilter])

  const stats = useMemo(() => {
    return {
      staged: deliveries.filter((delivery) => delivery.status === 'staged').length,
      inTransit: deliveries.filter((delivery) => delivery.status === 'in-transit').length,
      delivered: deliveries.filter((delivery) => delivery.status === 'delivered').length,
      delayed: deliveries.filter((delivery) => delivery.status === 'delayed').length,
    }
  }, [deliveries])

  const deliveredShare = deliveries.length
    ? Math.round((stats.delivered / deliveries.length) * 100)
    : 0
  const delayedShare = deliveries.length ? Math.round((stats.delayed / deliveries.length) * 100) : 0

  const selectedDelivery = useMemo(
    () => deliveries.find((delivery) => delivery.id === selectedId) ?? null,
    [deliveries, selectedId],
  )

  const columns = useMemo<readonly DataTableColumn<Delivery>[]>(
    () => [
      {
        id: 'run',
        header: 'Run',
        sortValue: (delivery) => delivery.reference,
        cell: (delivery) => (
          <div className={styles.routeCell}>
            <span className={styles.reference}>{delivery.reference}</span>
            <span className={styles.route}>
              {delivery.origin} → {delivery.destination}
            </span>
          </div>
        ),
      },
      {
        id: 'crew',
        header: 'Crew',
        cell: (delivery) => <AvatarGroup users={delivery.crew} max={3} size="sm" />,
      },
      {
        id: 'load',
        header: 'Load',
        cell: (delivery) => (
          <div className={styles.loadCell}>
            <span className={styles.loadName}>{delivery.itemSummary}</span>
            <span className={styles.loadMeta}>
              <span className="mono">{formatNumber(delivery.quantity)}</span> items · {delivery.vehicle}
            </span>
          </div>
        ),
      },
      {
        id: 'scheduledAt',
        header: 'Scheduled',
        sortValue: (delivery) => new Date(delivery.scheduledAt),
        cell: (delivery) => <span className="mono">{formatDateTime(delivery.scheduledAt)}</span>,
      },
      {
        id: 'status',
        header: 'Status',
        sortValue: (delivery) => statusLabels[delivery.status],
        cell: (delivery) => (
          <Badge tone={statusTones[delivery.status]} dot>
            {statusLabels[delivery.status]}
          </Badge>
        ),
      },
      {
        id: 'actions',
        header: <span className="sr-only">Actions</span>,
        align: 'right',
        cell: (delivery) => (
          <ActionButton
            variant="ghost"
            aria-label={`View details for ${delivery.reference}`}
            onClick={() => setSelectedId(delivery.id)}
          >
            View
          </ActionButton>
        ),
      },
    ],
    [],
  )

  const clearFilters = () => {
    setSearch('')
    setStatusFilter('all')
  }

  const handleStatusChange = async (delivery: Delivery, nextStatus: DeliveryStatus) => {
    setPendingStatus(nextStatus)
    try {
      const updatedStatus = await updateDeliveryStatus(delivery.id, nextStatus)
      setStatusOverrides((previous) => ({ ...previous, [delivery.id]: updatedStatus }))
      toast.success(
        'Delivery updated',
        `${delivery.reference} is now ${statusLabels[updatedStatus].toLowerCase()}.`,
      )
    } catch (updateError) {
      toast.error('Could not update delivery', errorMessage(updateError))
    } finally {
      setPendingStatus(null)
    }
  }

  const selectedAction = selectedDelivery ? nextDeliveryAction(selectedDelivery.status) : null

  return (
    <section className={page.page}>
      <header className={page.header}>
        <h1>{copy.title}</h1>
        <p className={page.lede}>{copy.summary}</p>
      </header>

      {error ? (
        <StatePanel
          variant="error"
          title="Couldn't load deliveries"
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
                label="Staged runs"
                value={stats.staged}
                accent="forest"
                context="Packed and waiting for a driver"
              />
              <StatCard
                icon={Truck}
                label="In transit"
                value={stats.inTransit}
                accent="amber"
                context="Moving toward shelter doors"
              />
              <StatCard
                icon={CircleCheck}
                label="Delivered"
                value={stats.delivered}
                accent="forest"
                meter={{ value: deliveredShare, label: 'Share of runs delivered' }}
                context={`${deliveredShare}% of runs completed`}
              />
              <StatCard
                icon={AlertTriangle}
                label="Delayed"
                value={stats.delayed}
                accent="terracotta"
                meter={{ value: delayedShare, label: 'Share of runs delayed' }}
                context="Needs a reroute or check-in"
              />
            </div>
          ) : null}

          <div className={`${page.toolbar} ${page.filterBar}`}>
            <div className={page.toolbarGroup}>
              <SearchField
                value={search}
                onChange={setSearch}
                ariaLabel="Search deliveries"
                placeholder="Search run, destination, or crew…"
              />
              <FilterSelect
                label="Filter by delivery status"
                value={statusFilter}
                options={statusOptions}
                onChange={setStatusFilter}
              />
            </div>
            {!loading && data ? (
              <p className={page.toolbarNote}>
                {filteredDeliveries.length} of {deliveries.length} runs
              </p>
            ) : null}
          </div>

          <DataTable
            columns={columns}
            rows={filteredDeliveries}
            getRowId={(delivery) => delivery.id}
            caption="Delivery runs"
            loading={loading}
            pageSize={6}
            initialSort={initialSort}
            emptyTitle="No delivery runs match"
            emptyDescription="Try a different search term or delivery status."
            emptyAction={
              <ActionButton variant="secondary" onClick={clearFilters}>
                Clear filters
              </ActionButton>
            }
          />
        </>
      )}

      <SlideOverDrawer
        open={Boolean(selectedDelivery)}
        onClose={() => setSelectedId(null)}
        title={selectedDelivery?.reference ?? 'Delivery run'}
        description={
          selectedDelivery
            ? `${selectedDelivery.origin} → ${selectedDelivery.destination}`
            : undefined
        }
        footer={
          selectedDelivery ? (
            <>
              <ActionButton variant="secondary" onClick={() => setSelectedId(null)}>
                Close
              </ActionButton>
              {selectedAction ? (
                <ActionButton
                  variant="primary"
                  loading={pendingStatus === selectedAction.nextStatus}
                  disabled={pendingStatus !== null}
                  onClick={() => void handleStatusChange(selectedDelivery, selectedAction.nextStatus)}
                >
                  {selectedAction.label}
                </ActionButton>
              ) : null}
            </>
          ) : undefined
        }
      >
        {selectedDelivery ? (
          <div className={styles.detail}>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Status</span>
              <Badge tone={statusTones[selectedDelivery.status]} dot>
                {statusLabels[selectedDelivery.status]}
              </Badge>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Origin</span>
              <span className={styles.detailValue}>{selectedDelivery.origin}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Destination</span>
              <span className={styles.detailValue}>{selectedDelivery.destination}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Load</span>
              <span className={styles.detailValue}>
                {selectedDelivery.itemSummary} · {formatNumber(selectedDelivery.quantity)} items
              </span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Vehicle</span>
              <span className={styles.detailValue}>{selectedDelivery.vehicle}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Scheduled</span>
              <span className={styles.detailValue}>{formatDateTime(selectedDelivery.scheduledAt)}</span>
            </div>
            <div className={styles.crewBlock}>
              <span className={styles.detailLabel}>Crew</span>
              <div className={styles.crewRow}>
                <AvatarGroup users={selectedDelivery.crew} max={4} size="md" />
                <span className={styles.crewNames}>
                  {selectedDelivery.crew.map((member) => member.name).join(', ')}
                </span>
              </div>
            </div>
            <div className={styles.notes}>
              <span className={styles.detailLabel}>Run notes</span>
              <p>{selectedDelivery.notes}</p>
            </div>
          </div>
        ) : null}
      </SlideOverDrawer>
    </section>
  )
}
