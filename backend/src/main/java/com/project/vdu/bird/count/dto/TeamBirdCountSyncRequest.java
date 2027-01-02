package com.project.vdu.bird.count.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record TeamBirdCountSyncRequest(
		@NotNull @Positive Long teamId,
		@NotNull @Positive Long competitionId,
		@NotNull List<@NotNull @Valid TeamBirdCountSyncItemRequest> birds) {

	@AssertTrue
	public boolean isBirdIdsUnique() {
		if (birds == null) {
			return true;
		}
		Set<Long> birdIds = new HashSet<>();
		for (TeamBirdCountSyncItemRequest bird : birds) {
			if (bird != null && bird.birdId() != null && !birdIds.add(bird.birdId())) {
				return false;
			}
		}
		return true;
	}
}
