package com.project.vdu.bird.count.dto;

public record BirdCountDetailsResponse(
		Long birdId,
		String nameUk,
		String nameLatin,
		int count) {
}
