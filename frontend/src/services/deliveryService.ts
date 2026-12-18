import { deliveries } from '../data/deliveries.ts'
import type { Delivery, DeliveryStatus } from '../types/delivery.ts'
import { delay } from './delay.ts'

export async function fetchDeliveries(): Promise<readonly Delivery[]> {
  await delay()
  return deliveries.map((delivery) => ({
    ...delivery,
    crew: delivery.crew.map((member) => ({ ...member })),
  }))
}

export async function updateDeliveryStatus(_id: string, status: DeliveryStatus): Promise<DeliveryStatus> {
  await delay(350)
  return status
}
