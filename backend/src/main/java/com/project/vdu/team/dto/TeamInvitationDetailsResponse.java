package com.project.vdu.team.dto;

import com.project.vdu.competition.CompetitionParticipationStatus;

import java.time.Instant;
import java.time.LocalDate;

public record TeamInvitationDetailsResponse(
		Long teamId,
		String teamName,
		Long competitionId,
		String competitionName,
		LocalDate startDate,
		LocalDate endDate,
		CompetitionParticipationStatus status,
		Instant expiresAt) {
}
