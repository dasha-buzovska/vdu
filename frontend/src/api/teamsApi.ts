import { apiClient } from './apiClient'

export type CreateTeamRequest = {
  name: string
  regionId: number
}

export type CreatedTeam = {
  id: number
  name: string
}

export function createTeam(
  competitionId: number,
  request: CreateTeamRequest,
): Promise<CreatedTeam> {
  return apiClient.post<CreatedTeam>(`/competitions/${competitionId}/teams`, request, {
    authenticated: true,
  })
}
