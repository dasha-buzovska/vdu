import { apiClient } from './apiClient'

export interface Bird {
  id: number
  nameUk: string
  nameLatin: string
}

export type BirdRarityStatus = 'COMMON' | 'UNCOMMON' | 'RARE'
export type ManagedBirdRarityStatus = Exclude<BirdRarityStatus, 'COMMON'>
export type BirdSeason = 'SPRING' | 'SUMMER' | 'AUTUMN' | 'WINTER' | 'ALL_YEAR'

export interface BirdCatalogEntry extends Bird {
  rarityStatus: BirdRarityStatus
}

export interface BirdRequest {
  nameUk: string
  nameLatin: string
}

export interface BirdRarityRecord {
  id: number
  birdId: number
  status: ManagedBirdRarityStatus
  regionId: number | null
  regionName: string | null
  season: BirdSeason | null
}

export interface BirdRarityRequest {
  status: ManagedBirdRarityStatus
  regionId?: number
  season?: BirdSeason
}

export function getBirds(search?: string): Promise<Bird[]> {
  const trimmedSearch = search?.trim()
  return apiClient.get<Bird[]>('/birds', {
    authenticated: true,
    ...(trimmedSearch ? { params: { search: trimmedSearch } } : {}),
  })
}

export function getBirdCatalog(search?: string): Promise<BirdCatalogEntry[]> {
  const trimmedSearch = search?.trim()
  return apiClient.get<BirdCatalogEntry[]>('/birds/catalog', {
    authenticated: true,
    ...(trimmedSearch ? { params: { search: trimmedSearch } } : {}),
  })
}

export function getBirdRarities(birdId: number): Promise<BirdRarityRecord[]> {
  return apiClient.get<BirdRarityRecord[]>(`/birds/${birdId}/rarities`, {
    authenticated: true,
  })
}

export function createBirdRarity(
  birdId: number,
  request: BirdRarityRequest,
): Promise<BirdRarityRecord> {
  return apiClient.post<BirdRarityRecord>(`/birds/${birdId}/rarities`, request, {
    authenticated: true,
  })
}

export function updateBirdRarity(
  birdId: number,
  rarityId: number,
  request: BirdRarityRequest,
): Promise<BirdRarityRecord> {
  return apiClient.put<BirdRarityRecord>(
    `/birds/${birdId}/rarities/${rarityId}`,
    request,
    { authenticated: true },
  )
}

export function deleteBirdRarity(birdId: number, rarityId: number): Promise<void> {
  return apiClient.delete<void>(`/birds/${birdId}/rarities/${rarityId}`, {
    authenticated: true,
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
