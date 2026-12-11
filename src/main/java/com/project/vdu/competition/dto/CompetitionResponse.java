package com.project.vdu.competition.dto;

import com.project.vdu.competition.CompetitionStatus;

import java.time.LocalDate;

public record CompetitionResponse(
		Long id,
		String name,
		LocalDate startDate,
		LocalDate endDate,
		CompetitionStatus status) {
}
