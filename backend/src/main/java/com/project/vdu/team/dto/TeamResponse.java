package com.project.vdu.team.dto;

import com.project.vdu.region.dto.RegionResponse;

import java.time.LocalDateTime;
import java.util.List;

public record TeamResponse(
		Long id,
		String name,
		LocalDateTime createdAt,
		Long competitionId,
		Long captainUserId,
		RegionResponse region,
		List<CompetitionAssociationResponse> competitions) {
}
