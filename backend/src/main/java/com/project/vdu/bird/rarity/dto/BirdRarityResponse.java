package com.project.vdu.bird.rarity.dto;

import com.project.vdu.bird.rarity.BirdRarityStatus;
import com.project.vdu.bird.rarity.BirdSeason;

public record BirdRarityResponse(
		Long id,
		Long birdId,
		BirdRarityStatus status,
		Long regionId,
		String regionName,
		BirdSeason season) {
}
