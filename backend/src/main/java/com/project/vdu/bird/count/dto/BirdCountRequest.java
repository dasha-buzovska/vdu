package com.project.vdu.bird.count.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record BirdCountRequest(
		@NotNull @Positive Long teamId,
		@NotNull @Positive Long competitionId,
		@NotEmpty List<@NotNull @Valid BirdCountItemRequest> birds) {

	@AssertTrue
	public boolean isBirdIdsUnique() {
		if (birds == null) {
			return true;
		}
		Set<Long> birdIds = new HashSet<>();
		for (BirdCountItemRequest bird : birds) {
			if (bird != null && bird.birdId() != null && !birdIds.add(bird.birdId())) {
				return false;
			}
		}
		return true;
	}
}
