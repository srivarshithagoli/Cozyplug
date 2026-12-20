import type {
  AllocationItem,
  AllocationMatch,
  AllocationRecord,
  AllocationStatus,
  AllocationWorkspace,
  OpenAllocationRequest,
} from '../types/allocation.ts'
import type { ShelterRequest } from '../types/shelter.ts'
import type { RequestStatus } from '../types/status.ts'

const API_URL = 'http://localhost:8080/api/allocations'

interface ApiResponse<T> {
  success: boolean
  message?: string
  data: T
}

interface BackendDonation {
  id: string
  donorId: string
  title: string
  description: string | null
  category: string
  quantity: number
  location: string
  status: string
  createdAt: string
  updatedAt: string
}

interface BackendOpenShelterRequest {
  id: string
  reference: string
  shelter: string
  contactName: string
  contactRole: string | null
  need: string
  category: string
  quantity: number
  allocatedQuantity: number
  remainingQuantity: number
  status: string
  distanceKm: number | null
  requestedAt: string
  neededBy: string | null
  notes: string | null
}

interface BackendAllocation {
  id: string
  donationId: string
  shelterRequestId: string
  quantity: number
  matchScore: number | null
  status: string
  donationTitle: string | null
  donationCategory: string | null
  donationLocation: string | null
  shelterName: string | null
  shelterReference: string | null
  requestNeed: string | null
  createdAt: string
  updatedAt: string
}

interface BackendMatch {
  donationId: string
  donationTitle: string
  shelterRequestId: string
  shelterReference: string
  shelterName: string
  category: string
  urgency: string
  suggestedQuantity: number
  score: number
  distanceKm: number | null
  reason: string
}

interface BackendWorkspace {
  availableDonations: BackendDonation[]
  openRequests: BackendOpenShelterRequest[]
  allocations: BackendAllocation[]
  matches: BackendMatch[]
}

const categoryMap: Record<string, ShelterRequest['category']> = {
  COATS: 'Coats',
  BLANKETS: 'Blankets',
  BOOTS: 'Boots',
  SOCKS: 'Socks',
  WINTER_KITS: 'Winter kits',
  HYGIENE_KITS: 'Hygiene kits',
}

const requestStatusMap: Record<string, RequestStatus> = {
  CRITICAL: 'critical',
  HIGH: 'high',
  OPEN: 'open',
  IN_TRANSIT: 'in-transit',
  FULFILLED: 'fulfilled',
}

const allocationStatusMap: Record<string, AllocationStatus> = {
  ASSIGNED: 'assigned',
  CONFIRMED: 'confirmed',
}

function mapCategory(category: string): ShelterRequest['category'] {
  const mapped = categoryMap[category]
  if (!mapped) {
    throw new Error(`Unknown inventory category: ${category}`)
  }
  return mapped
}

function mapRequestStatus(status: string): RequestStatus {
  const mapped = requestStatusMap[status]
  if (!mapped) {
    throw new Error(`Unknown shelter request status: ${status}`)
  }
  return mapped
}

function mapAllocationStatus(status: string): AllocationStatus {
  const mapped = allocationStatusMap[status]
  if (!mapped) {
    throw new Error(`Unknown allocation status: ${status}`)
  }
  return mapped
}

function skuPrefixForDonation(donation: BackendDonation): string {
  const text = `${donation.title} ${donation.description ?? ''}`.toLowerCase()
  if (text.includes('blanket') || text.includes('fleece') || text.includes('quilt')) return 'BLK'
  if (text.includes('boot') || text.includes('footwear')) return 'BOT'
  if (text.includes('sock')) return 'SDK'
  if (text.includes('hygiene') || text.includes('soap')) return 'HYG'
  if (text.includes('kit')) return 'KIT'
  if (text.includes('coat') || text.includes('parka') || text.includes('jacket')) return 'COT'
  return donation.category.slice(0, 3).toUpperCase()
}

function formatSku(donation: BackendDonation): string {
  const suffix = donation.id.replace(/[^a-zA-Z0-9]/g, '').slice(0, 4).toUpperCase() || '0000'
  return `${skuPrefixForDonation(donation)}-${suffix}`
}

function mapDonationToItem(
  donation: BackendDonation,
  bestScoresByDonationId: Map<string, number>,
): AllocationItem {
  return {
    id: donation.id,
    sku: formatSku(donation),
    name: donation.title,
    quantity: donation.quantity,
    unit: donation.quantity === 1 ? 'item' : 'items',
    condition: 'good',
    distanceScore: bestScoresByDonationId.get(donation.id) ?? 0,
  }
}

function mapOpenRequest(request: BackendOpenShelterRequest): OpenAllocationRequest {
  return {
    id: request.id,
    reference: request.reference,
    shelter: request.shelter,
    contactName: request.contactName,
    contactRole: request.contactRole ?? '',
    need: request.need,
    category: mapCategory(request.category),
    quantity: request.quantity,
    allocatedQuantity: request.allocatedQuantity,
    remainingQuantity: request.remainingQuantity,
    status: mapRequestStatus(request.status),
    distanceKm: request.distanceKm ?? 0,
    requestedAt: request.requestedAt,
    neededBy: request.neededBy ?? '',
    notes: request.notes ?? '',
  }
}

function mapAllocation(allocation: BackendAllocation): AllocationRecord {
  return {
    id: allocation.id,
    donationId: allocation.donationId,
    shelterRequestId: allocation.shelterRequestId,
    quantity: allocation.quantity,
    matchScore: allocation.matchScore ?? 0,
    status: mapAllocationStatus(allocation.status),
    donationTitle: allocation.donationTitle ?? 'Donation',
    donationCategory: allocation.donationCategory,
    donationLocation: allocation.donationLocation,
    shelterName: allocation.shelterName ?? 'Shelter',
    shelterReference: allocation.shelterReference ?? '',
    requestNeed: allocation.requestNeed ?? '',
    createdAt: allocation.createdAt,
    updatedAt: allocation.updatedAt,
  }
}

function mapMatch(match: BackendMatch): AllocationMatch {
  return {
    ...match,
    category: mapCategory(match.category),
    urgency: mapRequestStatus(match.urgency),
  }
}

async function apiRequest<T>(url: string, options?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...options?.headers,
    },
  })

  if (!response.ok) {
    const body = (await response.json().catch(() => null)) as { message?: string } | null
    throw new Error(body?.message ?? `Request failed (${response.status})`)
  }

  if (response.status === 204) {
    return undefined as T
  }

  const body = (await response.json()) as ApiResponse<T>
  return body.data
}

export async function fetchAllocationWorkspace(): Promise<AllocationWorkspace> {
  const workspace = await apiRequest<BackendWorkspace>(`${API_URL}/workspace`)

  const bestScores = new Map<string, number>()
  for (const match of workspace.matches) {
    const current = bestScores.get(match.donationId)
    if (current === undefined || match.score > current) {
      bestScores.set(match.donationId, match.score)
    }
  }

  return {
    availableDonations: workspace.availableDonations.map((donation) =>
      mapDonationToItem(donation, bestScores),
    ),
    openRequests: workspace.openRequests.map(mapOpenRequest),
    allocations: workspace.allocations.map(mapAllocation),
    matches: workspace.matches.map(mapMatch),
  }
}

export async function fetchAllocationPool(): Promise<readonly AllocationItem[]> {
  const workspace = await fetchAllocationWorkspace()
  return workspace.availableDonations
}

export async function createAllocation(
  donationId: string,
  shelterRequestId: string,
  quantity?: number,
): Promise<AllocationRecord> {
  const body = quantity !== undefined ? { donationId, shelterRequestId, quantity } : { donationId, shelterRequestId }
  const created = await apiRequest<BackendAllocation>(API_URL, {
    method: 'POST',
    body: JSON.stringify(body),
  })
  return mapAllocation(created)
}

export async function confirmAllocation(allocationId: string): Promise<AllocationRecord> {
  const updated = await apiRequest<BackendAllocation>(
    `${API_URL}/${encodeURIComponent(allocationId)}/confirm`,
    { method: 'PATCH' },
  )
  return mapAllocation(updated)
}

export async function deleteAllocation(allocationId: string): Promise<void> {
  await apiRequest<void>(`${API_URL}/${encodeURIComponent(allocationId)}`, {
    method: 'DELETE',
  })
}
