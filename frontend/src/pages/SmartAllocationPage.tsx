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
import {
  confirmAllocation as confirmAllocationApi,
  createAllocation,
  deleteAllocation,
  fetchAllocationWorkspace,
} from '../services/allocationService.ts'
import {
  ALLOCATION_DRAG_MIME,
  type AllocationItem,
  type AllocationRecord,
  type OpenAllocationRequest,
} from '../types/allocation.ts'
import { errorMessage } from '../utils/errors.ts'
import { formatNumber } from '../utils/format.ts'
import page from './page.module.css'
import styles from './SmartAllocationPage.module.css'

const noAllocations: readonly AllocationItem[] = []
const noRequests: readonly OpenAllocationRequest[] = []
const noRecords: readonly AllocationRecord[] = []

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
  const workspaceResource = useAsyncData(fetchAllocationWorkspace)
  const [selectedAllocationId, setSelectedAllocationId] = useState<string | null>(null)
  const [dragOverRequestId, setDragOverRequestId] = useState<string | null>(null)
  const [busyKey, setBusyKey] = useState<string | null>(null)

  const loading = workspaceResource.loading && !workspaceResource.data
  const error = workspaceResource.error
  const pool = workspaceResource.data?.availableDonations ?? noAllocations
  const requests = workspaceResource.data?.openRequests ?? noRequests
  const allocations = workspaceResource.data?.allocations ?? noRecords

  const poolById = useMemo(() => new Map(pool.map((item) => [item.id, item])), [pool])

  const allocationsByRequestId = useMemo(() => {
    const grouped = new Map<string, AllocationRecord[]>()
    for (const allocation of allocations) {
      const existing = grouped.get(allocation.shelterRequestId)
      if (existing) {
        existing.push(allocation)
      } else {
        grouped.set(allocation.shelterRequestId, [allocation])
      }
    }
    return grouped
  }, [allocations])

  const bestMatchByRequestId = useMemo(() => {
    const best = new Map<string, number>()
    for (const match of workspaceResource.data?.matches ?? []) {
      const current = best.get(match.shelterRequestId)
      if (current === undefined || match.score > current) {
        best.set(match.shelterRequestId, match.score)
      }
    }
    return best
  }, [workspaceResource.data])

  const selectedAllocation = useMemo(
    () => pool.find((item) => item.id === selectedAllocationId) ?? null,
    [pool, selectedAllocationId],
  )

  const stats = useMemo(() => {
    const matchedOpenRequests = requests.filter(
      (request) => (allocationsByRequestId.get(request.id)?.length ?? 0) > 0,
    ).length
    const confirmedCount = allocations.filter(
      (allocation) => allocation.status === 'confirmed',
    ).length
    return {
      available: pool.length,
      openRequests: requests.length,
      matched: allocations.length,
      matchedOpenRequests,
      confirmed: confirmedCount,
    }
  }, [pool, requests, allocations, allocationsByRequestId])

  const matchShare = stats.openRequests
    ? Math.min(100, Math.round((stats.matchedOpenRequests / stats.openRequests) * 100))
    : 0
  const confirmShare = stats.matched
    ? Math.min(100, Math.round((stats.confirmed / stats.matched) * 100))
    : 0

  const assignAllocation = async (request: OpenAllocationRequest, allocation: AllocationItem) => {
    if (busyKey) return
    setBusyKey(`assign:${request.id}`)
    setDragOverRequestId(null)
    try {
      const created = await createAllocation(allocation.id, request.id)
      setSelectedAllocationId(null)
      toast.success(
        'Donation matched',
        `${formatNumber(created.quantity)} of ${allocation.sku} assigned to ${request.shelter}.`,
      )
      workspaceResource.reload()
    } catch (assignError) {
      toast.error('Could not assign donation', errorMessage(assignError))
    } finally {
      setBusyKey(null)
    }
  }

  const removeAssignment = async (allocation: AllocationRecord) => {
    if (busyKey) return
    setBusyKey(`remove:${allocation.id}`)
    try {
      await deleteAllocation(allocation.id)
      toast.info('Match removed', `${allocation.donationTitle} returned to available donations.`)
      workspaceResource.reload()
    } catch (removeError) {
      toast.error('Could not remove match', errorMessage(removeError))
    } finally {
      setBusyKey(null)
    }
  }

  const confirmAssignment = async (request: OpenAllocationRequest, allocation: AllocationRecord) => {
    if (busyKey) return
    setBusyKey(`confirm:${allocation.id}`)
    try {
      await confirmAllocationApi(allocation.id)
      toast.success(
        'Allocation confirmed',
        `${request.reference} · ${request.shelter} is ready for dispatch.`,
      )
      workspaceResource.reload()
    } catch (confirmError) {
      toast.error('Could not confirm allocation', errorMessage(confirmError))
    } finally {
      setBusyKey(null)
    }
  }

  const handleDrop = (request: OpenAllocationRequest, event: DragEvent<HTMLElement>) => {
    event.preventDefault()
    setDragOverRequestId(null)
    const allocationId = parseDraggedAllocationId(event.dataTransfer.getData(ALLOCATION_DRAG_MIME))
    if (!allocationId) return
    const allocation = poolById.get(allocationId)
    if (!allocation) return
    void assignAllocation(request, allocation)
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
          onAction={workspaceResource.reload}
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
              context={`${stats.available} lots ready to assign`}
            />
            <StatCard
              icon={House}
              label="Open shelter requests"
              value={stats.openRequests}
              accent="amber"
              context={`${requests.length} shelters waiting for a match`}
            />
            <StatCard
              icon={Waypoints}
              label="Matched donations"
              value={stats.matched}
              accent="forest"
              meter={{ value: matchShare, label: 'Share of open requests matched' }}
              context={`${stats.matchedOpenRequests} of ${stats.openRequests} open requests matched`}
            />
            <StatCard
              icon={CircleCheck}
              label="Confirmed matches"
              value={stats.confirmed}
              accent="forest"
              meter={{ value: confirmShare, label: 'Share of matched donations confirmed' }}
              context={`${confirmShare}% of matched donations confirmed`}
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
                <Badge tone="neutral">{pool.length} available</Badge>
              </header>

              {pool.length === 0 ? (
                <StatePanel
                  variant="empty"
                  title="No available donations"
                  description="Remove an unconfirmed match or add a new donation to populate the pool."
                />
              ) : (
                <div className={styles.cardList}>
                  {pool.map((allocation) => (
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
                <Badge tone="neutral">{requests.length} open</Badge>
              </header>

              {requests.length === 0 ? (
                <StatePanel
                  variant="empty"
                  title="No open shelter requests"
                  description="New needs from shelters will appear here."
                />
              ) : (
                <div className={styles.requestList}>
                  {requests.map((request) => {
                    const matchedList = allocationsByRequestId.get(request.id) ?? []
                    const isDragOver = dragOverRequestId === request.id
                    const alreadyMatchedDonation =
                      selectedAllocation
                        ? matchedList.some((item) => item.donationId === selectedAllocation.id)
                        : false
                    const canAssignSelected =
                      Boolean(selectedAllocation) &&
                      request.remainingQuantity > 0 &&
                      !alreadyMatchedDonation
                    const bestScore = bestMatchByRequestId.get(request.id)

                    return (
                      <article
                        key={request.id}
                        className={styles.request}
                        data-dragover={isDragOver ? 'true' : undefined}
                        data-confirmed={
                          matchedList.length > 0 &&
                          matchedList.every((item) => item.status === 'confirmed')
                            ? 'true'
                            : undefined
                        }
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
                            {formatNumber(request.remainingQuantity)} remaining of{' '}
                            {formatNumber(request.quantity)}
                          </span>
                          <span>
                            <MapPin size={14} strokeWidth={1.9} aria-hidden="true" />
                            {request.distanceKm.toFixed(1)} km away
                          </span>
                          {bestScore !== undefined ? (
                            <Badge tone="accent">Best score {bestScore}</Badge>
                          ) : null}
                        </div>

                        {matchedList.length > 0 ? (
                          matchedList.map((matched) => {
                            const isConfirmed = matched.status === 'confirmed'
                            return (
                              <div key={matched.id} className={styles.match}>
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
                                <p className={styles.matchSku}>
                                  {matched.donationCategory ?? 'DONATION'}
                                </p>
                                <p className={styles.matchName}>
                                  {matched.donationTitle} ·{' '}
                                  <span className="mono">{formatNumber(matched.quantity)}</span>{' '}
                                  items · score{' '}
                                  <span className="mono">{matched.matchScore}</span>
                                </p>
                                <div className={styles.requestActions}>
                                  {!isConfirmed ? (
                                    <ActionButton
                                      variant="ghost"
                                      icon={X}
                                      loading={busyKey === `remove:${matched.id}`}
                                      disabled={busyKey !== null}
                                      onClick={() => void removeAssignment(matched)}
                                    >
                                      Remove
                                    </ActionButton>
                                  ) : null}
                                  <ActionButton
                                    variant={isConfirmed ? 'secondary' : 'primary'}
                                    icon={Check}
                                    loading={busyKey === `confirm:${matched.id}`}
                                    disabled={isConfirmed || busyKey !== null}
                                    onClick={() => void confirmAssignment(request, matched)}
                                  >
                                    {isConfirmed ? 'Confirmed' : 'Confirm allocation'}
                                  </ActionButton>
                                </div>
                              </div>
                            )
                          })
                        ) : (
                          <div className={styles.dropZone} data-active={isDragOver ? 'true' : undefined}>
                            <span className={styles.dropIcon} aria-hidden="true">
                              <Package size={18} strokeWidth={1.9} />
                            </span>
                            <p>Drop a donation here</p>
                            <span>Or select a card and assign it below</span>
                          </div>
                        )}

                        {canAssignSelected && selectedAllocation ? (
                          <div className={styles.assignRow}>
                            <ActionButton
                              variant="secondary"
                              icon={Plus}
                              loading={busyKey === `assign:${request.id}`}
                              disabled={busyKey !== null}
                              onClick={() => void assignAllocation(request, selectedAllocation)}
                            >
                              {`Assign ${selectedAllocation.sku}`}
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
