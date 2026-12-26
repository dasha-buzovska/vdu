import { apiClient } from './apiClient'

export type CreateTeamRequest = {
  name: string
  regionId: number
}

export type CreatedTeam = {
  id: number
  name: string
}

export type CompetitionParticipationStatus = 'NOT_STARTED' | 'IN_PROGRESS' | 'FINISHED'

export type TeamInvitationDetails = {
  teamId: number
  teamName: string
  competitionId: number
  competitionName: string
  startDate: string
  endDate: string
  status: CompetitionParticipationStatus
  expiresAt: string
}

export function createTeam(
  competitionId: number,
  request: CreateTeamRequest,
): Promise<CreatedTeam> {
  return apiClient.post<CreatedTeam>(`/competitions/${competitionId}/teams`, request, {
    authenticated: true,
  })
}
