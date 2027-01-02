package com.project.vdu.bird.count.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record TeamBirdCountSyncItemRequest(
		@NotNull @Positive Long birdId,
		@NotNull @PositiveOrZero Integer quantity) {
}
