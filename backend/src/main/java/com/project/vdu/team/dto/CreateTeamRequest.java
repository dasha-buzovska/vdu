package com.project.vdu.team.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTeamRequest(
		@NotBlank @Size(max = 255) String name,
		@NotNull Long regionId) {

	public CreateTeamRequest {
		if (name != null) {
			name = name.trim();
		}
	}
}
