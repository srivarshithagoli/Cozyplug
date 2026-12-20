import type { ShelterRequest } from '../types/shelter.ts'
import type { RequestStatus } from '../types/status.ts'

const API_URL = 'http://localhost:8080/api/shelter-requests'

interface ApiResponse<T> {
  success: boolean
  message?: string
  data: T
}

interface BackendShelterRequest {
  id: string
  reference: string
  shelter: string
  contactName: string
  contactRole: string | null
  need: string
  category: string
  quantity: number
  status: string
  distanceKm: number | null
  requestedAt: string
  neededBy: string | null
  notes: string | null
}

const categoryMap: Record<string, ShelterRequest['category']> = {
  COATS: 'Coats',
  BLANKETS: 'Blankets',
  BOOTS: 'Boots',
  SOCKS: 'Socks',
  WINTER_KITS: 'Winter kits',
  HYGIENE_KITS: 'Hygiene kits',
}

const statusMap: Record<string, RequestStatus> = {
  CRITICAL: 'critical',
  HIGH: 'high',
  OPEN: 'open',
  IN_TRANSIT: 'in-transit',
  FULFILLED: 'fulfilled',
}

function mapCategory(category: string): ShelterRequest['category'] {
  const mapped = categoryMap[category]

  if (!mapped) {
    throw new Error(`Unknown shelter request category: ${category}`)
  }

  return mapped
}

function mapStatus(status: string): RequestStatus {
  const mapped = statusMap[status]

  if (!mapped) {
    throw new Error(`Unknown shelter request status: ${status}`)
  }

  return mapped
}

function toBackendStatus(status: RequestStatus): string {
  return status === 'in-transit' ? 'IN_TRANSIT' : status.toUpperCase()
}

function mapRequest(request: BackendShelterRequest): ShelterRequest {
  return {
    ...request,
    contactRole: request.contactRole ?? '',
    category: mapCategory(request.category),
    status: mapStatus(request.status),
    distanceKm: request.distanceKm ?? 0,
    neededBy: request.neededBy ?? '',
    notes: request.notes ?? '',
  }
}

async function request<T>(
  url: string,
  options?: RequestInit,
): Promise<T> {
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

  const body = (await response.json()) as ApiResponse<T>
  return body.data
}

export async function fetchShelterRequests(): Promise<readonly ShelterRequest[]> {
  const requests = await request<BackendShelterRequest[]>(API_URL)
  return requests.map(mapRequest)
}

export async function updateShelterRequestStatus(
  id: string,
  status: RequestStatus,
): Promise<RequestStatus> {
  const updated = await request<BackendShelterRequest>(
    `${API_URL}/${encodeURIComponent(id)}/status`,
    {
      method: 'PATCH',
      body: JSON.stringify({ status: toBackendStatus(status) }),
    },
  )

  return mapStatus(updated.status)
}
