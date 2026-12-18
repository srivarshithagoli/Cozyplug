export const collectionPointStatuses = ['open', 'limited', 'closed'] as const

export type CollectionPointStatus = (typeof collectionPointStatuses)[number]

export interface CollectionPoint {
  id: string
  name: string
  neighborhood: string
  address: string
  status: CollectionPointStatus
  hours: string
  capacityPercent: number
  acceptedItems: readonly string[]
  lead: string
  volunteers: number
  lastIntake: string
}
