package com.project.vdu.team.dto;

import com.project.vdu.team.TeamMembershipRole;

import java.time.LocalDateTime;

public record TeamResponse(
		Long id,
		String name,
		LocalDateTime createdAt,
		Long competitionId,
		Long captainUserId,
		TeamMembershipRole captainRole) {
}
