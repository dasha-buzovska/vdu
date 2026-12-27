package com.project.vdu.bird.count.dto;

import java.util.List;

public record BirdCountResponse(List<BirdCountItemResponse> birds) {
}
