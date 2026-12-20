package com.project.vdu.bird.rarity.dto;

public record BirdCatalogResponse(
		Long id,
		String nameUk,
		String nameLatin,
		String rarityStatus) {
}
