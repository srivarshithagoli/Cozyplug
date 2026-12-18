import { shelterRequests } from '../data/shelterRequests.ts'
import type { ShelterRequest } from '../types/shelter.ts'
import type { RequestStatus } from '../types/status.ts'
import { delay } from './delay.ts'

export async function fetchShelterRequests(): Promise<readonly ShelterRequest[]> {
  await delay()
  return shelterRequests.map((request) => ({ ...request }))
}

export async function updateShelterRequestStatus(_id: string, status: RequestStatus): Promise<RequestStatus> {
  await delay(350)
  return status
}
