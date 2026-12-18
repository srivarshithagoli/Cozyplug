import { collectionPoints } from '../data/collectionPoints.ts'
import type { CollectionPoint } from '../types/collection.ts'
import { delay } from './delay.ts'

export async function fetchCollectionPoints(): Promise<readonly CollectionPoint[]> {
  await delay()
  return collectionPoints.map((point) => ({ ...point, acceptedItems: [...point.acceptedItems] }))
}
