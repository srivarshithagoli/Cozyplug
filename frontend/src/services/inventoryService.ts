
import type { InventoryItem, InventoryStatus, InventoryCategory } from '../types/inventory.ts'
import type { AllocationCondition } from '../types/allocation.ts'

const API_URL = 'http://localhost:8080/api/donations'

interface Donation {
  id: string
  donorId: string
  title: string
  description?: string
  category: string
  quantity: number
  location: string
  status: 'AVAILABLE' | 'RESERVED' | 'DONATED'
  createdAt: string
  updatedAt: string
}

interface ApiResponse<T> {
  success: boolean
  message?: string
  data: T
}

function mapCategory(category: string): InventoryCategory {
  const value = category.toUpperCase()

  if (value === 'WINTER_ESSENTIALS') return 'Winter kits'
  if (value === 'CLOTHING') return 'Coats'
  if (value === 'FOOD') return 'Hygiene kits'
  if (value === 'BOOKS_AND_STATIONERY') return 'Winter kits'
  if (value === 'HOUSEHOLD_ITEMS') return 'Blankets'

  return 'Winter kits'
}

function mapDonation(donation: Donation): InventoryItem {
  const status: InventoryStatus =
    donation.status === 'RESERVED' || donation.status === 'DONATED'
      ? 'reserved'
      : donation.quantity <= 3
        ? 'low'
        : 'available'

  const condition: AllocationCondition = 'new'

  return {
    id: donation.id,
    sku: `DON-${donation.id.slice(0, 8).toUpperCase()}`,
    name: donation.title,
    category: mapCategory(donation.category),
    quantity: donation.quantity,
    condition,
    location: donation.location,
    receivedAt: donation.createdAt,
    status,
  }
}

async function request<T>(url: string, options?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...options?.headers,
    },
  })

  if (!response.ok) {
    let message = `Request failed (${response.status})`
    try {
      const body = await response.json()
      message = body.message ?? message
    } catch {
      // Keep the HTTP status message.
    }
    throw new Error(message)
  }

  if (response.status === 204) {
    return undefined as T
  }

  const body = (await response.json()) as ApiResponse<T>
  return body.data
}

export async function fetchInventoryItems(): Promise<readonly InventoryItem[]> {
  const donations = await request<Donation[]>(API_URL)
  return donations.map(mapDonation)
}

export async function setInventoryReservation(
  id: string,
  reserved: boolean,
): Promise<InventoryStatus> {
  const existing = await request<Donation>(`${API_URL}/${encodeURIComponent(id)}`)

  const updated = await request<Donation>(`${API_URL}/${encodeURIComponent(id)}`, {
    method: 'PUT',
    body: JSON.stringify({
      ...existing,
      status: reserved ? 'RESERVED' : 'AVAILABLE',
    }),
  })

  return updated.status === 'RESERVED' || updated.status === 'DONATED' ? 'reserved' : 'available'
}
