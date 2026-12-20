package com.project.vdu.bird.rarity.dto;

import com.project.vdu.bird.rarity.BirdRarityStatus;
import com.project.vdu.bird.rarity.BirdSeason;
import jakarta.validation.constraints.NotNull;

public record BirdRarityRequest(
		@NotNull BirdRarityStatus status,
		Long regionId,
		BirdSeason season) {
}
