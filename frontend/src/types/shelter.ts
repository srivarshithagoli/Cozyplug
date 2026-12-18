import type { InventoryCategory } from './inventory.ts'
import type { RequestStatus } from './status.ts'

export interface ShelterRequest {
  id: string
  reference: string
  shelter: string
  contactName: string
  contactRole: string
  need: string
  category: InventoryCategory
  quantity: number
  status: RequestStatus
  distanceKm: number
  requestedAt: string
  neededBy: string
  notes: string
}
