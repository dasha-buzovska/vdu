package com.project.vdu.team.dto;

import com.project.vdu.bird.count.dto.BirdCountDetailsResponse;
import com.project.vdu.region.dto.RegionResponse;
import com.project.vdu.user.UserRole;

import java.util.List;

public record MyTeamResponse(
		Long teamId,
		String teamName,
		RegionResponse region,
		UserRole role,
		List<BirdCountDetailsResponse> birdCounts) {
}
