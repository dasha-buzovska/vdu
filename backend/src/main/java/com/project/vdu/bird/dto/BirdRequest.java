package com.project.vdu.bird.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BirdRequest(
		@NotBlank @Size(max = 100) String nameUk,
		@NotBlank @Size(max = 100) String nameLatin) {
}
