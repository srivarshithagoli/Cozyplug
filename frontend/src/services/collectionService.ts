import type {
  CollectionPoint,
  CollectionPointStatus,
} from '../types/collection.ts'

const API_URL = 'http://localhost:8080/api/collection-points'

interface ApiResponse<T> {
  success: boolean
  message?: string
  data: T
}

interface BackendCollectionPoint {
  id: string
  name: string
  neighborhood: string
  address: string
  status: string
  hours: string
  capacityPercent: number
  acceptedItems: string[] | null
  lead: string
  volunteers: number
  lastIntake: string
}

export async function fetchCollectionPoints(): Promise<readonly CollectionPoint[]> {
  const response = await fetch(API_URL)

  if (!response.ok) {
    const body = (await response.json().catch(() => null)) as { message?: string } | null
    throw new Error(body?.message ?? `Failed to fetch collection points (${response.status})`)
  }

  const result = (await response.json()) as ApiResponse<BackendCollectionPoint[]>

  return result.data.map((point) => ({
    ...point,
    status: point.status.toLowerCase() as CollectionPointStatus,
    acceptedItems: [...(point.acceptedItems ?? [])],
  }))
}
