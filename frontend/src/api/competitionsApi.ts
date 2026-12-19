import { apiClient } from './apiClient'

export type Competition = {
  id: number
  name: string
  startDate: string
  endDate: string
  status: 'DRAFT' | 'PUBLISHED'
}

export type CreateCompetitionRequest = Pick<Competition, 'name' | 'startDate' | 'endDate'>
export type UpdateCompetitionRequest = CreateCompetitionRequest & Partial<Pick<Competition, 'status'>>

export function getCompetitions(): Promise<Competition[]> {
  return apiClient.get<Competition[]>('/competitions', { authenticated: true })
}

export function getCompetition(id: number): Promise<Competition> {
  return apiClient.get<Competition>(`/competitions/${id}`, { authenticated: true })
}

export function createCompetition(request: CreateCompetitionRequest): Promise<Competition> {
  return apiClient.post<Competition>('/competitions', request, { authenticated: true })
}

export function updateCompetition(
  id: number,
  request: UpdateCompetitionRequest,
): Promise<Competition> {
  return apiClient.put<Competition>(`/competitions/${id}`, request, { authenticated: true })
}
