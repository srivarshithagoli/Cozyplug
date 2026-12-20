import type { ShelterRequest } from './shelter.ts'

export const allocationConditions = ['new', 'gently-used', 'good', 'fair'] as const

export type AllocationCondition = (typeof allocationConditions)[number]

export type AllocationStatus = 'assigned' | 'confirmed'

export interface AllocationItem {
  id: string
  sku: string
  name?: string
  quantity: number
  unit?: string
  condition: AllocationCondition
  /** Fit score from 0 to 100; higher is a better match. */
  distanceScore: number
}

export interface AllocationRecord {
  id: string
  donationId: string
  shelterRequestId: string
  quantity: number
  matchScore: number
  status: AllocationStatus
  donationTitle: string
  donationCategory: string | null
  donationLocation: string | null
  shelterName: string
  shelterReference: string
  requestNeed: string
  createdAt: string
  updatedAt: string
}

export interface AllocationMatch {
  donationId: string
  donationTitle: string
  shelterRequestId: string
  shelterReference: string
  shelterName: string
  category: ShelterRequest['category']
  urgency: ShelterRequest['status']
  suggestedQuantity: number
  score: number
  distanceKm: number | null
  reason: string
}

export interface OpenAllocationRequest extends ShelterRequest {
  allocatedQuantity: number
  remainingQuantity: number
}

export interface AllocationWorkspace {
  availableDonations: readonly AllocationItem[]
  openRequests: readonly OpenAllocationRequest[]
  allocations: readonly AllocationRecord[]
  matches: readonly AllocationMatch[]
}

export const ALLOCATION_DRAG_MIME = 'application/x-cozyplug-allocation'
