package com.project.vdu.competition.dto;

import com.project.vdu.competition.CompetitionStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateCompetitionRequest(
		@NotBlank @Size(max = 255) String name,
		@NotNull LocalDate startDate,
		@NotNull LocalDate endDate,
		@NotNull CompetitionStatus status) {
}
