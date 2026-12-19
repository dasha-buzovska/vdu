package com.project.vdu.team.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateTeamRequest(
		@NotBlank @Size(max = 255) String name,
		Long regionId) {

	public UpdateTeamRequest {
		if (name != null) {
			name = name.trim();
		}
	}
}
