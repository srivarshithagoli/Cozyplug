export const deliveryStatuses = ['staged', 'in-transit', 'delivered', 'delayed'] as const

export type DeliveryStatus = (typeof deliveryStatuses)[number]

export interface DeliveryCrewMember {
  id: string
  name: string
  initials?: string
  imageUrl?: string
}

export interface Delivery {
  id: string
  reference: string
  origin: string
  destination: string
  itemSummary: string
  quantity: number
  status: DeliveryStatus
  scheduledAt: string
  crew: readonly DeliveryCrewMember[]
  vehicle: string
  notes: string
}
