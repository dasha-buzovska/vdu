import { apiClient } from './apiClient'

export type CreateTeamRequest = {
  name: string
  regionId: number
}

export type CreatedTeam = {
  id: number
  name: string
}

export type MyTeam = {
  teamId: number
  teamName: string
  region: {
    id: number
    name: string
  } | null
  role: 'USER' | 'ADMIN'
}

export type TeamInvitationResponse = {
  invitationLink: string
  expiresAt: string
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

export function getTeamInvitationDetails(token: string): Promise<TeamInvitationDetails> {
  return apiClient.get<TeamInvitationDetails>(
    `/team-invitations/${encodeURIComponent(token)}`,
  )
}

export function getMyTeam(competitionId: number): Promise<MyTeam | undefined> {
  return apiClient.get<MyTeam | undefined>(
    `/competitions/${competitionId}/my-team`,
    { authenticated: true },
  )
}

export function createTeamInvitation(
  teamId: number,
  competitionId: number,
): Promise<TeamInvitationResponse> {
  return apiClient.post<TeamInvitationResponse>(
    `/teams/${teamId}/competitions/${competitionId}/invitations`,
    undefined,
    { authenticated: true },
  )
}

export function createTeam(
  competitionId: number,
  request: CreateTeamRequest,
): Promise<CreatedTeam> {
  return apiClient.post<CreatedTeam>(`/competitions/${competitionId}/teams`, request, {
    authenticated: true,
  })
}
