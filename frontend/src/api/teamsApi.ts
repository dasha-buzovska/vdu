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
  birdCounts: BirdCountDetails[]
}

export type BirdCountDetails = {
  birdId: number
  nameUk: string
  nameLatin: string
  count: number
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

export type BirdCountItem = {
  birdId: number
  quantity: number
}

export type TeamBirdCountSyncItem = {
  birdId: number
  quantity: number
}

export type BirdCountItemResult = {
  birdId: number
  addedQuantity: number
  totalCount: number
}

export type BirdCountResponse = {
  birds: BirdCountItemResult[]
}

export function getTeamInvitationDetails(token: string): Promise<TeamInvitationDetails> {
  return apiClient.get<TeamInvitationDetails>(
    `/team-invitations/${encodeURIComponent(token)}`,
  )
}

export function addBirdCounts(
  token: string,
  teamId: number,
  competitionId: number,
  birds: BirdCountItem[],
): Promise<BirdCountResponse> {
  return apiClient.post<BirdCountResponse>(
    `/team-invitations/${encodeURIComponent(token)}/bird-counts`,
    { teamId, competitionId, birds },
  )
}

export function synchronizeTeamBirdCounts(
  teamId: number,
  competitionId: number,
  birds: TeamBirdCountSyncItem[],
): Promise<BirdCountDetails[]> {
  return apiClient.put<BirdCountDetails[]>(
    `/teams/${teamId}/competitions/${competitionId}/bird-counts`,
    { teamId, competitionId, birds },
    { authenticated: true },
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
