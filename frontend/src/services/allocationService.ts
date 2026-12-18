import { allocationPool } from '../data/allocationPool.ts'
import type { AllocationItem } from '../types/allocation.ts'
import { delay } from './delay.ts'

export async function fetchAllocationPool(): Promise<readonly AllocationItem[]> {
  await delay()
  return allocationPool.map((item) => ({ ...item }))
}
