package com.project.vdu.bird.count.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record BirdCountItemRequest(
		@NotNull @Positive Long birdId,
		@NotNull @Positive Integer quantity) {
}
