package com.project.vdu.team.dto;

import java.time.Instant;
import java.time.LocalDate;

public record TeamInvitationDetailsResponse(
		Long teamId,
		String teamName,
		Long competitionId,
		String competitionName,
		LocalDate startDate,
		LocalDate endDate,
		Instant expiresAt) {
}
