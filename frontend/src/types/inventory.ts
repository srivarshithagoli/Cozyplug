import type { AllocationCondition } from './allocation.ts'

export const inventoryCategories = ['Coats', 'Blankets', 'Boots', 'Socks', 'Winter kits', 'Hygiene kits'] as const

export type InventoryCategory = (typeof inventoryCategories)[number]

export const inventoryStatuses = ['available', 'reserved', 'low'] as const

export type InventoryStatus = (typeof inventoryStatuses)[number]

export interface InventoryItem {
  id: string
  sku: string
  name: string
  category: InventoryCategory
  quantity: number
  condition: AllocationCondition
  location: string
  receivedAt: string
  status: InventoryStatus
}
