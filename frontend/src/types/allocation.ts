export const allocationConditions = ['new', 'gently-used', 'good', 'fair'] as const

export type AllocationCondition = (typeof allocationConditions)[number]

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

export const ALLOCATION_DRAG_MIME = 'application/x-cozyplug-allocation'
