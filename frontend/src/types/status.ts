export const requestStatuses = ['critical', 'high', 'open', 'in-transit', 'fulfilled'] as const

export type RequestStatus = (typeof requestStatuses)[number]
