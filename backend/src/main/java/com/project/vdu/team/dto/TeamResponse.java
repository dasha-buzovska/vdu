package com.project.vdu.team.dto;

import com.project.vdu.region.dto.RegionResponse;
import com.project.vdu.team.TeamMembershipRole;

import java.time.LocalDateTime;
import java.util.List;

public record TeamResponse(
		Long id,
		String name,
		LocalDateTime createdAt,
		Long competitionId,
		Long captainUserId,
		TeamMembershipRole captainRole,
		RegionResponse region,
		List<CompetitionAssociationResponse> competitions) {
}
