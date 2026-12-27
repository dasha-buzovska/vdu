package com.project.vdu.team.dto;

import com.project.vdu.region.dto.RegionResponse;
import com.project.vdu.user.UserRole;

public record MyTeamResponse(
		Long teamId,
		String teamName,
		RegionResponse region,
		UserRole role) {
}
