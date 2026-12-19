import { apiClient } from './apiClient'

export type Region = {
  id: number
  name: string
}

export function getRegions(): Promise<Region[]> {
  return apiClient.get<Region[]>('/regions', { authenticated: true })
}
