import { apiClient } from './apiClient'

export interface Bird {
  id: number
  nameUk: string
  nameLatin: string
}

export interface BirdRequest {
  nameUk: string
  nameLatin: string
}

export function getBirds(search?: string): Promise<Bird[]> {
  const trimmedSearch = search?.trim()
  return apiClient.get<Bird[]>('/birds', {
    authenticated: true,
    ...(trimmedSearch ? { params: { search: trimmedSearch } } : {}),
  })
}

export function createBird(request: BirdRequest): Promise<Bird> {
  return apiClient.post<Bird>('/birds', request, { authenticated: true })
}

export function updateBird(id: number, request: BirdRequest): Promise<Bird> {
  return apiClient.put<Bird>(`/birds/${id}`, request, { authenticated: true })
}

export function deleteBird(id: number): Promise<void> {
  return apiClient.delete<void>(`/birds/${id}`, { authenticated: true })
}
