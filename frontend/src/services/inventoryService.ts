import { inventoryItems } from '../data/inventory.ts'
import type { InventoryItem, InventoryStatus } from '../types/inventory.ts'
import { delay } from './delay.ts'

export async function fetchInventoryItems(): Promise<readonly InventoryItem[]> {
  await delay()
  return inventoryItems.map((item) => ({ ...item }))
}

export async function setInventoryReservation(_id: string, reserved: boolean): Promise<InventoryStatus> {
  await delay(350)
  return reserved ? 'reserved' : 'available'
}
