package com.project.vdu.bird.count.dto;

public record BirdCountItemResponse(
		Long birdId,
		int addedQuantity,
		int totalCount) {
}
