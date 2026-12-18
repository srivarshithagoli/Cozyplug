import { useMemo, useState, type DragEvent } from 'react'
import { Check, CircleCheck, House, MapPin, Package, Plus, Waypoints, X } from 'lucide-react'
import { ActionButton } from '../components/action-button/ActionButton.tsx'
import { AllocationCard } from '../components/allocation-card/AllocationCard.tsx'
import { Badge } from '../components/badge/Badge.tsx'
import { StatCard } from '../components/stat-card/StatCard.tsx'
import { StatePanel } from '../components/state-panel/StatePanel.tsx'
import { StatusBadge } from '../components/status-badge/StatusBadge.tsx'
import { sectionCopy } from '../config/navigation.ts'
import { useAsyncData } from '../hooks/useAsyncData.ts'
import { useToast } from '../hooks/useToast.ts'
import { fetchAllocationPool } from '../services/allocationService.ts'
import { fetchShelterRequests } from '../services/shelterService.ts'
import { ALLOCATION_DRAG_MIME, type AllocationItem } from '../types/allocation.ts'
import type { ShelterRequest } from '../types/shelter.ts'
import { formatNumber } from '../utils/format.ts'
import page from './page.module.css'
import styles from './SmartAllocationPage.module.css'

const noAllocations: readonly AllocationItem[] = []
const noRequests: readonly ShelterRequest[] = []

function parseDraggedAllocationId(raw: string): string | null {
  try {
    const parsed: unknown = JSON.parse(raw)
    if (typeof parsed === 'object' && parsed !== null && 'id' in parsed && typeof parsed.id === 'string') {
      return parsed.id
    }
  } catch {
    return null
  }
  return null
}

export function SmartAllocationPage() {
  const copy = sectionCopy['/smart-allocation']
  const toast = useToast()
  const poolResource = useAsyncData(fetchAllocationPool)
  const requestsResource = useAsyncData(fetchShelterRequests)
  const [assignments, setAssignments] = useState<Partial<Record<string, string>>>({})
  const [confirmed, setConfirmed] = useState<Partial<Record<string, boolean>>>({})
  const [selectedAllocationId, setSelectedAllocationId] = useState<string | null>(null)
  const [dragOverRequestId, setDragOverRequestId] = useState<string | null>(null)

  const loading = poolResource.loading || requestsResource.loading
  const error = poolResource.error ?? requestsResource.error
  const pool = poolResource.data ?? noAllocations
  const requests = requestsResource.data ?? noRequests

  const retry = () => {
    poolResource.reload()
    requestsResource.reload()
  }

  const poolById = useMemo(() => new Map(pool.map((item) => [item.id, item])), [pool])

  const assignedIds = useMemo(() => {
    const ids = new Set<string>()
    Object.values(assignments).forEach((allocationId) => {
      if (allocationId) ids.add(allocationId)
    })
    return ids
  }, [assignments])

  const availablePool = useMemo(
    () => pool.filter((item) => !assignedIds.has(item.id)),
    [pool, assignedIds],
  )

  const activeRequests = useMemo(
    () => requests.filter((request) => request.status !== 'fulfilled'),
    [requests],
  )

  const selectedAllocation = useMemo(
    () => availablePool.find((item) => item.id === selectedAllocationId) ?? null,
    [availablePool, selectedAllocationId],
  )

  const stats = useMemo(
    () => ({
      available: availablePool.length,
      openRequests: activeRequests.length,
      matched: Object.values(assignments).filter(
        (allocationId) => typeof allocationId === 'string' && poolById.has(allocationId),
      ).length,
      confirmed: activeRequests.filter((request) => confirmed[request.id]).length,
    }),
    [availablePool, activeRequests, assignments, poolById, confirmed],
  )

  const matchShare = stats.openRequests
    ? Math.min(100, Math.round((stats.matched / stats.openRequests) * 100))
    : 0
  const confirmShare = stats.matched
    ? Math.min(100, Math.round((stats.confirmed / stats.matched) * 100))
    : 0

  const assignAllocation = (request: ShelterRequest, allocation: AllocationItem) => {
    setAssignments((previous) => ({ ...previous, [request.id]: allocation.id }))
    setConfirmed((previous) => {
      if (!(request.id in previous)) return previous
      const next = { ...previous }
      delete next[request.id]
      return next
    })
    setSelectedAllocationId(null)
    setDragOverRequestId(null)
    toast.success('Donation matched', `${allocation.sku} assigned to ${request.shelter}.`)
  }

  const removeAssignment = (request: ShelterRequest) => {
    const allocationId = assignments[request.id]
    const allocation = allocationId ? poolById.get(allocationId) : undefined
    setAssignments((previous) => {
      const next = { ...previous }
      delete next[request.id]
      return next
    })
    setConfirmed((previous) => {
      if (!(request.id in previous)) return previous
      const next = { ...previous }
      delete next[request.id]
      return next
    })
    if (allocation) {
      toast.info('Match removed', `${allocation.sku} returned to available donations.`)
    }
  }

  const confirmAllocation = (request: ShelterRequest) => {
    setConfirmed((previous) => ({ ...previous, [request.id]: true }))
    toast.success(
      'Allocation confirmed',
      `${request.reference} · ${request.shelter} is ready for dispatch.`,
    )
  }

  const handleDrop = (request: ShelterRequest, event: DragEvent<HTMLElement>) => {
    event.preventDefault()
    setDragOverRequestId(null)
    const allocationId = parseDraggedAllocationId(event.dataTransfer.getData(ALLOCATION_DRAG_MIME))
    if (!allocationId) return
    const allocation = poolById.get(allocationId)
    if (!allocation) return
    assignAllocation(request, allocation)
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
          title="Couldn't load the allocation workspace"
          description={error}
          actionLabel="Try again"
          onAction={retry}
        />
      ) : loading ? (
        <StatePanel
          variant="loading"
          title="Loading allocation workspace…"
          description="Fetching available donations and open shelter requests."
        />
      ) : (
        <>
          <div className={page.statGrid}>
            <StatCard
              icon={Package}
              label="Available donations"
              value={stats.available}
              accent="forest"
              context={`${stats.available} of ${pool.length} lots in the pool`}
            />
            <StatCard
              icon={House}
              label="Open shelter requests"
              value={stats.openRequests}
              accent="amber"
              context={`${activeRequests.length} shelters waiting for a match`}
            />
            <StatCard
              icon={Waypoints}
              label="Matched donations"
              value={stats.matched}
              accent="forest"
              meter={{ value: matchShare, label: 'Share of open requests matched' }}
              context={`${matchShare}% of open requests matched`}
            />
            <StatCard
              icon={CircleCheck}
              label="Confirmed matches"
              value={stats.confirmed}
              accent="forest"
              meter={{ value: confirmShare, label: 'Share of matched donations confirmed' }}
              context={`${confirmShare}% ready for dispatch`}
            />
          </div>

          <div className={page.toolbar}>
            <p className={page.toolbarNote}>
              Drag a donation card onto a shelter request, or select a card and assign it without
              dragging.
            </p>
            {selectedAllocation ? (
              <Badge tone="accent" dot>
                Selected: {selectedAllocation.sku}
              </Badge>
            ) : null}
          </div>

          <div className={styles.board}>
            <section className={styles.column} aria-labelledby="available-donations-heading">
              <header className={styles.columnHeader}>
                <h2 id="available-donations-heading">Available donations</h2>
                <Badge tone="neutral">{availablePool.length} available</Badge>
              </header>

              {availablePool.length === 0 ? (
                <StatePanel
                  variant="empty"
                  title="Every donation is matched"
                  description="Remove a match from a request to return it to the available pool."
                />
              ) : (
                <div className={styles.cardList}>
                  {availablePool.map((allocation) => (
                    <AllocationCard
                      key={allocation.id}
                      allocation={allocation}
                      selected={selectedAllocationId === allocation.id}
                      dragHint="Drag to a request, or select to assign"
                      onSelect={() =>
                        setSelectedAllocationId((current) =>
                          current === allocation.id ? null : allocation.id,
                        )
                      }
                    />
                  ))}
                </div>
              )}
            </section>

            <section className={styles.column} aria-labelledby="open-requests-heading">
              <header className={styles.columnHeader}>
                <h2 id="open-requests-heading">Open shelter requests</h2>
                <Badge tone="neutral">{activeRequests.length} open</Badge>
              </header>

              {activeRequests.length === 0 ? (
                <StatePanel
                  variant="empty"
                  title="No open shelter requests"
                  description="New needs from shelters will appear here."
                />
              ) : (
                <div className={styles.requestList}>
                  {activeRequests.map((request) => {
                    const allocationId = assignments[request.id]
                    const matched = allocationId ? poolById.get(allocationId) : undefined
                    const isConfirmed = Boolean(confirmed[request.id])
                    const isDragOver = dragOverRequestId === request.id

                    return (
                      <article
                        key={request.id}
                        className={styles.request}
                        data-dragover={isDragOver ? 'true' : undefined}
                        data-confirmed={isConfirmed ? 'true' : undefined}
                        onDragOver={(event) => {
                          event.preventDefault()
                          event.dataTransfer.dropEffect = 'move'
                          if (dragOverRequestId !== request.id) setDragOverRequestId(request.id)
                        }}
                        onDragLeave={(event) => {
                          const nextTarget = event.relatedTarget
                          if (nextTarget instanceof Node && event.currentTarget.contains(nextTarget)) return
                          setDragOverRequestId((current) => (current === request.id ? null : current))
                        }}
                        onDrop={(event) => handleDrop(request, event)}
                      >
                        <div className={styles.requestTop}>
                          <div className={styles.requestIdentity}>
                            <p className={styles.requestShelter}>
                              {request.shelter} · {request.reference}
                            </p>
                            <h3 className={styles.requestNeed}>{request.need}</h3>
                          </div>
                          <StatusBadge status={request.status} />
                        </div>

                        <div className={styles.requestMeta}>
                          <span>
                            <Package size={14} strokeWidth={1.9} aria-hidden="true" />
                            {formatNumber(request.quantity)} requested
                          </span>
                          <span>
                            <MapPin size={14} strokeWidth={1.9} aria-hidden="true" />
                            {request.distanceKm.toFixed(1)} km away
                          </span>
                        </div>

                        {matched ? (
                          <div className={styles.match}>
                            <div className={styles.matchHeader}>
                              <span className={styles.matchLabel}>Matched donation</span>
                              {isConfirmed ? (
                                <Badge tone="positive" dot>
                                  Confirmed
                                </Badge>
                              ) : (
                                <Badge tone="accent">Pending confirmation</Badge>
                              )}
                            </div>
                            <p className={styles.matchSku}>{matched.sku}</p>
                            <p className={styles.matchName}>
                              {matched.name} ·{' '}
                              <span className="mono">{formatNumber(matched.quantity)}</span>{' '}
                              {matched.unit ?? 'items'} · score{' '}
                              <span className="mono">{matched.distanceScore}</span>
                            </p>
                            <div className={styles.requestActions}>
                              <ActionButton
                                variant="ghost"
                                icon={X}
                                onClick={() => removeAssignment(request)}
                              >
                                Remove
                              </ActionButton>
                              <ActionButton
                                variant={isConfirmed ? 'secondary' : 'primary'}
                                icon={Check}
                                disabled={isConfirmed}
                                onClick={() => confirmAllocation(request)}
                              >
                                {isConfirmed ? 'Confirmed' : 'Confirm allocation'}
                              </ActionButton>
                            </div>
                          </div>
                        ) : (
                          <div className={styles.dropZone} data-active={isDragOver ? 'true' : undefined}>
                            <span className={styles.dropIcon} aria-hidden="true">
                              <Package size={18} strokeWidth={1.9} />
                            </span>
                            <p>Drop a donation here</p>
                            <span>Or select a card and assign it below</span>
                          </div>
                        )}

                        {selectedAllocation ? (
                          <div className={styles.assignRow}>
                            <ActionButton
                              variant="secondary"
                              icon={Plus}
                              onClick={() => assignAllocation(request, selectedAllocation)}
                            >
                              {matched
                                ? `Replace with ${selectedAllocation.sku}`
                                : `Assign ${selectedAllocation.sku}`}
                            </ActionButton>
                          </div>
                        ) : null}
                      </article>
                    )
                  })}
                </div>
              )}
            </section>
          </div>
        </>
      )}
    </section>
  )
}
