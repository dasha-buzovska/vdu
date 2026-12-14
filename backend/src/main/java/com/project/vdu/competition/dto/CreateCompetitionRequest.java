package com.project.vdu.competition.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateCompetitionRequest(
		@NotBlank @Size(max = 255) String name,
		@NotNull LocalDate startDate,
		@NotNull LocalDate endDate) {
}
