import { useMemo, useState } from 'react'
import { AlertOctagon, CircleCheck, House, Truck } from 'lucide-react'
import { ActionButton } from '../components/action-button/ActionButton.tsx'
import { DataTable, type DataTableColumn, type DataTableSort } from '../components/data-table/DataTable.tsx'
import { FilterSelect } from '../components/filter-select/FilterSelect.tsx'
import { SearchField } from '../components/search-field/SearchField.tsx'
import { SlideOverDrawer } from '../components/slide-over-drawer/SlideOverDrawer.tsx'
import { StatCard } from '../components/stat-card/StatCard.tsx'
import { StatePanel } from '../components/state-panel/StatePanel.tsx'
import { StatusBadge } from '../components/status-badge/StatusBadge.tsx'
import { sectionCopy } from '../config/navigation.ts'
import { useAsyncData } from '../hooks/useAsyncData.ts'
import { useToast } from '../hooks/useToast.ts'
import { fetchShelterRequests, updateShelterRequestStatus } from '../services/shelterService.ts'
import { requestStatuses, type RequestStatus } from '../types/status.ts'
import type { ShelterRequest } from '../types/shelter.ts'
import { errorMessage } from '../utils/errors.ts'
import { formatDateTime, formatNumber, formatShortDate } from '../utils/format.ts'
import page from './page.module.css'
import styles from './ShelterRequestsPage.module.css'

const statusLabels: Record<RequestStatus, string> = {
  critical: 'Urgent need',
  high: 'High need',
  open: 'Open',
  'in-transit': 'In Transit',
  fulfilled: 'Fulfilled',
}

const statusOptions = [
  { value: 'all', label: 'All statuses' },
  ...requestStatuses.map((status) => ({ value: status, label: statusLabels[status] })),
]

const urgencyOrder: Record<RequestStatus, number> = {
  critical: 0,
  high: 1,
  open: 2,
  'in-transit': 3,
  fulfilled: 4,
}

const initialSort: DataTableSort = { columnId: 'status', direction: 'asc' }

export function ShelterRequestsPage() {
  const copy = sectionCopy['/shelter-requests']
  const toast = useToast()
  const { data, loading, error, reload } = useAsyncData(fetchShelterRequests)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('all')
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [statusOverrides, setStatusOverrides] = useState<Partial<Record<string, RequestStatus>>>({})
  const [pendingTransition, setPendingTransition] = useState<RequestStatus | null>(null)

  const requests = useMemo(
    () =>
      (data ?? []).map((request) => {
        const override = statusOverrides[request.id]
        return override ? { ...request, status: override } : request
      }),
    [data, statusOverrides],
  )

  const filteredRequests = useMemo(() => {
    const query = search.trim().toLowerCase()
    return requests.filter((request) => {
      if (statusFilter !== 'all' && request.status !== statusFilter) return false
      if (!query) return true
      return [
        request.reference,
        request.shelter,
        request.need,
        request.contactName,
        request.category,
      ]
        .join(' ')
        .toLowerCase()
        .includes(query)
    })
  }, [requests, search, statusFilter])

  const stats = useMemo(() => {
    return {
      open: requests.filter((request) => request.status !== 'fulfilled').length,
      urgent: requests.filter(
        (request) => request.status === 'critical' || request.status === 'high',
      ).length,
      inTransit: requests.filter((request) => request.status === 'in-transit').length,
      fulfilled: requests.filter((request) => request.status === 'fulfilled').length,
    }
  }, [requests])

  const urgentShare = requests.length ? Math.round((stats.urgent / requests.length) * 100) : 0
  const fulfilledShare = requests.length ? Math.round((stats.fulfilled / requests.length) * 100) : 0

  const selectedRequest = useMemo(
    () => requests.find((request) => request.id === selectedId) ?? null,
    [requests, selectedId],
  )

  const columns = useMemo<readonly DataTableColumn<ShelterRequest>[]>(
    () => [
      {
        id: 'reference',
        header: 'Request',
        sortValue: (request) => request.reference,
        cell: (request) => (
          <div className={styles.requestCell}>
            <span className={styles.reference}>{request.reference}</span>
            <span className={styles.shelter}>{request.shelter}</span>
          </div>
        ),
      },
      {
        id: 'need',
        header: 'Need',
        sortValue: (request) => request.need,
        cell: (request) => (
          <div className={styles.needCell}>
            <span className={styles.needName}>{request.need}</span>
            <span className={styles.needMeta}>
              <span className="mono">{formatNumber(request.quantity)}</span> requested · {request.category}
            </span>
          </div>
        ),
      },
      {
        id: 'status',
        header: 'Status',
        sortValue: (request) => urgencyOrder[request.status],
        cell: (request) => <StatusBadge status={request.status} />,
      },
      {
        id: 'distance',
        header: 'Distance',
        align: 'right',
        sortValue: (request) => request.distanceKm,
        cell: (request) => <span className="mono">{request.distanceKm.toFixed(1)} km</span>,
      },
      {
        id: 'neededBy',
        header: 'Needed by',
        sortValue: (request) => new Date(request.neededBy),
        cell: (request) => <span className="mono">{formatShortDate(request.neededBy)}</span>,
      },
      {
        id: 'actions',
        header: <span className="sr-only">Actions</span>,
        align: 'right',
        cell: (request) => (
          <ActionButton
            variant="ghost"
            aria-label={`View details for ${request.reference}`}
            onClick={() => setSelectedId(request.id)}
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

  const handleStatusChange = async (request: ShelterRequest, nextStatus: RequestStatus) => {
    setPendingTransition(nextStatus)
    try {
      const updatedStatus = await updateShelterRequestStatus(request.id, nextStatus)
      setStatusOverrides((previous) => ({ ...previous, [request.id]: updatedStatus }))
      toast.success(
        'Request updated',
        `${request.reference} marked ${statusLabels[updatedStatus].toLowerCase()}.`,
      )
    } catch (updateError) {
      toast.error('Could not update request', errorMessage(updateError))
    } finally {
      setPendingTransition(null)
    }
  }

  const busy = pendingTransition !== null

  return (
    <section className={page.page}>
      <header className={page.header}>
        <h1>{copy.title}</h1>
        <p className={page.lede}>{copy.summary}</p>
      </header>

      {error ? (
        <StatePanel
          variant="error"
          title="Couldn't load shelter requests"
          description={error}
          actionLabel="Try again"
          onAction={reload}
        />
      ) : (
        <>
          {!loading && data ? (
            <div className={page.statGrid}>
              <StatCard
                icon={House}
                label="Open requests"
                value={stats.open}
                accent="forest"
                context={`${requests.length} requests on the board`}
              />
              <StatCard
                icon={AlertOctagon}
                label="Critical & high"
                value={stats.urgent}
                accent="terracotta"
                meter={{ value: urgentShare, label: 'Share of requests needing urgent action' }}
                context={`${urgentShare}% need priority matching`}
              />
              <StatCard
                icon={Truck}
                label="In transit"
                value={stats.inTransit}
                accent="amber"
                context="Runs on the road right now"
              />
              <StatCard
                icon={CircleCheck}
                label="Fulfilled"
                value={stats.fulfilled}
                accent="forest"
                meter={{ value: fulfilledShare, label: 'Share of requests fulfilled' }}
                context={`${fulfilledShare}% of all requests fulfilled`}
              />
            </div>
          ) : null}

          <div className={`${page.toolbar} ${page.filterBar}`}>
            <div className={page.toolbarGroup}>
              <SearchField
                value={search}
                onChange={setSearch}
                ariaLabel="Search shelter requests"
                placeholder="Search reference, shelter, or need…"
              />
              <FilterSelect
                label="Filter by request status"
                value={statusFilter}
                options={statusOptions}
                onChange={setStatusFilter}
              />
            </div>
            {!loading && data ? (
              <p className={page.toolbarNote}>
                {filteredRequests.length} of {requests.length} requests
              </p>
            ) : null}
          </div>

          <DataTable
            columns={columns}
            rows={filteredRequests}
            getRowId={(request) => request.id}
            caption="Shelter requests ranked by urgency"
            loading={loading}
            pageSize={6}
            initialSort={initialSort}
            emptyTitle="No shelter requests match"
            emptyDescription="Try a different search term or request status."
            emptyAction={
              <ActionButton variant="secondary" onClick={clearFilters}>
                Clear filters
              </ActionButton>
            }
          />
        </>
      )}

      <SlideOverDrawer
        open={Boolean(selectedRequest)}
        onClose={() => setSelectedId(null)}
        title={selectedRequest?.need ?? 'Shelter request'}
        description={
          selectedRequest ? `${selectedRequest.shelter} · ${selectedRequest.reference}` : undefined
        }
        footer={
          selectedRequest ? (
            <>
              <ActionButton variant="ghost" onClick={() => setSelectedId(null)}>
                Close
              </ActionButton>
              <ActionButton
                variant="secondary"
                loading={pendingTransition === 'in-transit'}
                disabled={
                  busy ||
                  selectedRequest.status === 'in-transit' ||
                  selectedRequest.status === 'fulfilled'
                }
                onClick={() => void handleStatusChange(selectedRequest, 'in-transit')}
              >
                Mark in transit
              </ActionButton>
              <ActionButton
                variant="primary"
                loading={pendingTransition === 'fulfilled'}
                disabled={busy || selectedRequest.status === 'fulfilled'}
                onClick={() => void handleStatusChange(selectedRequest, 'fulfilled')}
              >
                Mark fulfilled
              </ActionButton>
            </>
          ) : undefined
        }
      >
        {selectedRequest ? (
          <div className={styles.detail}>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Status</span>
              <StatusBadge status={selectedRequest.status} />
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Quantity</span>
              <span className={styles.detailValue}>{formatNumber(selectedRequest.quantity)} units</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Category</span>
              <span className={styles.detailValue}>{selectedRequest.category}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Contact</span>
              <span className={styles.detailValue}>
                {selectedRequest.contactName} · {selectedRequest.contactRole}
              </span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Distance</span>
              <span className={styles.detailValue}>{selectedRequest.distanceKm.toFixed(1)} km</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Requested</span>
              <span className={styles.detailValue}>{formatDateTime(selectedRequest.requestedAt)}</span>
            </div>
            <div className={styles.detailRow}>
              <span className={styles.detailLabel}>Needed by</span>
              <span className={styles.detailValue}>{formatDateTime(selectedRequest.neededBy)}</span>
            </div>
            <div className={styles.notes}>
              <span className={styles.detailLabel}>Notes</span>
              <p>{selectedRequest.notes}</p>
            </div>
          </div>
        ) : null}
      </SlideOverDrawer>
    </section>
  )
}
